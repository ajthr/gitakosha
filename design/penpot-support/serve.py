"""Serve the preview and plugin to the local Penpot instance."""
from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path


class PluginHandler(SimpleHTTPRequestHandler):
    def end_headers(self):
        origin = self.headers.get("Origin")
        if origin in {"http://localhost:9001", "http://127.0.0.1:9001"}:
            self.send_header("Access-Control-Allow-Origin", origin)
            self.send_header("Vary", "Origin")
        super().end_headers()


if __name__ == "__main__":
    handler = partial(PluginHandler, directory=str(Path(__file__).resolve().parent))
    with ThreadingHTTPServer(("127.0.0.1", 9403), handler) as server:
        print("Penpot plugin: http://localhost:9403/manifest.json", flush=True)
        server.serve_forever()
