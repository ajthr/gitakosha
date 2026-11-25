from hashlib import sha256
from typing import Any

from fastapi import Request
from fastapi.encoders import jsonable_encoder
from starlette.responses import JSONResponse, Response


class ApiError(Exception):
    def __init__(self, status: int, code: str, message: str) -> None:
        super().__init__(message)
        self.status = status
        self.code = code


def reply(
    request: Request,
    data: Any,
    *,
    error: ApiError | None = None,
    pagination: dict[str, Any] | None = None,
) -> Response:
    state = request.state
    stable_meta = {
        "apiVersion": "v1",
        "dataVersion": state.data_version,
        "clientClass": state.client_class,
    }
    if pagination is not None:
        stable_meta["pagination"] = pagination
    meta = {**stable_meta, "requestId": str(state.request_id)}
    headers = {"Cache-Control": "no-store"}
    if error is not None:
        return JSONResponse(
            {
                "data": None,
                "meta": meta,
                "error": {"code": error.code, "message": str(error)},
            },
            status_code=error.status,
            headers=headers,
        )
    payload = jsonable_encoder(data)
    if request.method == "GET" and request.url.path.startswith("/v1/"):
        # Use a weak validator because request IDs differ across equivalent responses.
        representation = JSONResponse({"data": payload, "meta": stable_meta}).body
        tag = f'"{sha256(representation).hexdigest()}"'
        headers = {
            "ETag": f"W/{tag}",
            "Cache-Control": "private, no-cache",
            "Vary": "X-Client-Id, X-Client-Version, X-API-Key, Origin",
        }
        candidates = {
            item.strip().removeprefix("W/")
            for item in request.headers.get("If-None-Match", "").split(",")
        }
        if tag in candidates or "*" in candidates:
            return Response(status_code=304, headers=headers)
    return JSONResponse({"data": payload, "meta": meta, "error": None}, headers=headers)
