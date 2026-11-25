from typing import cast

from a2wsgi import ASGIMiddleware
from a2wsgi.asgi import ASGIApp
from main import create_app

# The libraries use different type aliases for the same ASGI protocol.
application = ASGIMiddleware(cast(ASGIApp, create_app()))
