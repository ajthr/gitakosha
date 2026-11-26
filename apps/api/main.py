import hmac
import logging
import os
import time
from contextlib import asynccontextmanager
from dataclasses import dataclass
from datetime import UTC, datetime
from hashlib import sha256
from pathlib import Path
from secrets import randbits, token_bytes
from threading import Lock
from uuid import uuid4

import sqlalchemy as sa
import yaml
from content import router
from database import connect
from fastapi import FastAPI, Request
from fastapi.concurrency import run_in_threadpool
from fastapi.exceptions import RequestValidationError
from fastapi.middleware.cors import CORSMiddleware
from models import metadata
from protocol import ApiError, reply
from sqlalchemy.engine import Engine
from sqlalchemy.exc import SQLAlchemyError
from starlette.exceptions import HTTPException
from starlette.responses import HTMLResponse, JSONResponse

logger = logging.getLogger(__name__)
clients = metadata.tables["api_clients"]
releases = metadata.tables["data_releases"]
logs = metadata.tables["request_logs"]
CONTRACT_PATH = Path(__file__).resolve().parents[2] / "contracts" / "openapi.yaml"
SCALAR_HTML = """<!doctype html>
<html>
  <head>
    <title>Gitakosha API reference</title>
    <meta charset="utf-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1" />
  </head>
  <body>
    <script
      id="api-reference"
      data-url="/openapi.json"
      data-configuration='{"theme":"purple","hideDownloadButton":false}'>
    </script>
    <script src="https://cdn.jsdelivr.net/npm/@scalar/api-reference"></script>
  </body>
</html>"""


def load_contract() -> dict[str, object]:
    """Load the versioned OpenAPI contract used by the documentation routes."""
    try:
        with CONTRACT_PATH.open(encoding="utf8") as source:
            contract = yaml.safe_load(source)
    except (OSError, yaml.YAMLError) as exc:
        raise RuntimeError(f"Unable to load OpenAPI contract: {CONTRACT_PATH}") from exc
    if not isinstance(contract, dict) or contract.get("openapi") != "3.1.0":
        raise RuntimeError(f"Invalid OpenAPI contract: {CONTRACT_PATH}")
    return contract


@dataclass(frozen=True)
class Settings:
    database_url: str
    origins: tuple[str, ...] = ()
    log_secret: bytes = b""
    official_limit: int = 600
    anonymous_limit: int = 30

    @classmethod
    def from_env(cls) -> "Settings":
        return cls(
            database_url=os.environ["DATABASE_URL"],
            origins=tuple(
                filter(
                    None,
                    (item.strip() for item in os.getenv("CORS_ORIGINS", "").split(",")),
                )
            ),
            log_secret=os.getenv("LOG_IP_SECRET", "").encode(),
            official_limit=int(os.getenv("OFFICIAL_RATE_LIMIT", "600")),
            anonymous_limit=int(os.getenv("ANONYMOUS_RATE_LIMIT", "30")),
        )


class RateLimits:
    def __init__(self) -> None:
        self.lock = Lock()
        self.window = -1
        self.hits: dict[str, int] = {}

    def hit(self, key: str, limit: int) -> tuple[bool, int, int]:
        seconds = int(time.time())
        window, elapsed = divmod(seconds, 60)
        with self.lock:
            if window != self.window:
                self.window = window
                self.hits.clear()
            count = self.hits.get(key, 0) + 1
            self.hits[key] = min(limit + 1, count)
        return count <= limit, max(0, limit - count), 60 - elapsed


def identify(
    engine: Engine, request: Request, settings: Settings
) -> tuple[str, str | None, int, int]:
    client_id = request.headers.get("X-Client-Id", "")
    origin = request.headers.get("Origin")
    api_key = request.headers.get("X-API-Key", "")
    with engine.connect() as connection:
        version = connection.scalar(sa.select(sa.func.max(releases.c.version))) or 0
        if api_key and len(api_key) <= 256:
            digest = sha256(api_key.encode()).hexdigest()
            verified = connection.execute(
                sa.select(
                    clients.c.id,
                    clients.c.rate_limit_per_min,
                ).where(
                    clients.c.active.is_(True),
                    clients.c.kind == "registered",
                    clients.c.key_hash == digest,
                )
            ).first()
            if verified:
                return (
                    "registered",
                    verified.id,
                    max(1, verified.rate_limit_per_min),
                    version,
                )
    if (
        client_id in {"gita-web", "gita-admin"}
        and origin in settings.origins
        and request.headers.get("X-Client-Version")
    ):
        return "official", client_id, settings.official_limit, version
    known_id = (
        client_id if client_id in {"gita-web", "gita-admin", "gita-android"} else None
    )
    return "anonymous", known_id, settings.anonymous_limit, version


def record(
    engine: Engine, request: Request, status: int, elapsed: float, ip_hash: str
) -> None:
    route = request.scope.get("route")
    values = {
        "request_id": request.state.request_id,
        "client_id": request.state.client_id,
        "client_class": request.state.client_class,
        "client_version": request.headers.get("X-Client-Version", "")[:80] or None,
        "method": request.method,
        "route": getattr(route, "path", None) or "(unmatched)",
        "status": status,
        "latency_ms": int(elapsed * 1000),
        "cache_hit": status == 304,
        "ip_hash": ip_hash,
    }
    if engine.dialect.name == "sqlite":
        values["id"] = randbits(63)
    try:
        with engine.begin() as connection:
            connection.execute(logs.insert().values(**values))
    except SQLAlchemyError:
        logger.warning(
            "Request log could not be written for %s", request.state.request_id
        )


def create_app(settings: Settings | None = None) -> FastAPI:
    settings = settings or Settings.from_env()
    if min(settings.official_limit, settings.anonymous_limit) < 1:
        raise ValueError("Rate limits must be positive")
    engine = connect(settings.database_url)
    limiter = RateLimits()
    secret = settings.log_secret or token_bytes(32)

    @asynccontextmanager
    async def lifespan(_: FastAPI):
        yield
        engine.dispose()

    app = FastAPI(title="Gitakosha", lifespan=lifespan, openapi_url=None)
    app.state.engine = engine

    @app.exception_handler(ApiError)
    async def api_error(request: Request, exc: ApiError):
        return reply(request, None, error=exc)

    @app.exception_handler(RequestValidationError)
    async def validation_error(request: Request, _: RequestValidationError):
        return reply(
            request,
            None,
            error=ApiError(400, "INVALID_PARAM", "Invalid request parameters"),
        )

    @app.exception_handler(HTTPException)
    async def http_error(request: Request, exc: HTTPException):
        code = {404: "NOT_FOUND", 405: "METHOD_NOT_ALLOWED"}.get(
            exc.status_code, "INVALID_PARAM"
        )
        response = reply(
            request, None, error=ApiError(exc.status_code, code, str(exc.detail))
        )
        if exc.headers:
            response.headers.update(exc.headers)
        return response

    @app.middleware("http")
    async def handle_request(request: Request, call_next):
        start = time.monotonic()
        state = request.state
        state.today = datetime.now(UTC).date()
        state.request_id = uuid4()
        state.client_class, state.client_id, state.data_version = "anonymous", None, 0
        if request.url.path == "/healthz":
            response = await call_next(request)
            response.headers["X-Request-Id"] = str(state.request_id)
            return response
        ip = request.client.host if request.client else ""
        ip_hash = hmac.digest(secret, f"{state.today}:{ip}".encode(), "sha256").hex()
        try:
            (
                state.client_class,
                state.client_id,
                limit,
                state.data_version,
            ) = await run_in_threadpool(identify, engine, request, settings)
        except SQLAlchemyError:
            response = reply(
                request,
                None,
                error=ApiError(503, "UNAVAILABLE", "Database unavailable"),
            )
            response.headers["X-Request-Id"] = str(state.request_id)
            return response
        bucket = state.client_id if state.client_class == "registered" else ip_hash
        allowed, remaining, reset = limiter.hit(f"{state.client_class}:{bucket}", limit)
        if allowed:
            try:
                response = await call_next(request)
            except Exception:
                logger.exception("Request failed for %s", state.request_id)
                response = reply(
                    request,
                    None,
                    error=ApiError(500, "INTERNAL", "Unexpected server error"),
                )
        else:
            response = reply(
                request,
                None,
                error=ApiError(429, "RATE_LIMITED", "Request limit exceeded"),
            )
            response.headers["Retry-After"] = str(reset)
        response.headers.update(
            {
                "X-Request-Id": str(state.request_id),
                "RateLimit-Limit": str(limit),
                "RateLimit-Remaining": str(remaining),
                "RateLimit-Reset": str(reset),
            }
        )
        await run_in_threadpool(
            record,
            engine,
            request,
            response.status_code,
            time.monotonic() - start,
            ip_hash,
        )
        return response

    @app.get("/healthz")
    def health(request: Request):
        try:
            with engine.connect() as connection:
                request.state.data_version = (
                    connection.scalar(sa.select(sa.func.max(releases.c.version))) or 0
                )
        except SQLAlchemyError as exc:
            raise ApiError(503, "UNAVAILABLE", "Database unavailable") from exc
        return reply(request, {"status": "ok"})

    @app.get("/openapi.json", include_in_schema=False, response_class=JSONResponse)
    def openapi_contract() -> dict[str, object]:
        return load_contract()

    @app.get("/docs", include_in_schema=False, response_class=HTMLResponse)
    def scalar_docs() -> str:
        return SCALAR_HTML

    app.include_router(router)
    app.add_middleware(
        CORSMiddleware,
        allow_origins=list(settings.origins),
        allow_methods=["GET"],
        allow_headers=["X-Client-Id", "X-Client-Version", "X-API-Key", "If-None-Match"],
        expose_headers=[
            "ETag",
            "X-Request-Id",
            "RateLimit-Limit",
            "RateLimit-Remaining",
            "RateLimit-Reset",
            "Retry-After",
        ],
    )
    return app
