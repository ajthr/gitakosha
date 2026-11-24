import logging
import os
from contextlib import asynccontextmanager
from dataclasses import dataclass
from datetime import UTC, datetime
from uuid import uuid4

import sqlalchemy as sa
from database import connect
from fastapi import FastAPI, Request
from fastapi.exceptions import RequestValidationError
from fastapi.middleware.cors import CORSMiddleware
from models import metadata
from protocol import ApiError, reply
from sqlalchemy.exc import SQLAlchemyError
from starlette.exceptions import HTTPException

logger = logging.getLogger(__name__)
releases = metadata.tables["data_releases"]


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


def create_app(settings: Settings | None = None) -> FastAPI:
    settings = settings or Settings.from_env()
    if min(settings.official_limit, settings.anonymous_limit) < 1:
        raise ValueError("Rate limits must be positive")
    engine = connect(settings.database_url)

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
    async def initialize_request(request: Request, call_next):
        state = request.state
        state.today = datetime.now(UTC).date()
        state.request_id = uuid4()
        state.client_class, state.data_version = "anonymous", 0
        response = await call_next(request)
        response.headers["X-Request-Id"] = str(state.request_id)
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
