import json
import os
import re
import sys
import tempfile
import unittest
from contextlib import ExitStack
from dataclasses import replace
from hashlib import sha256
from pathlib import Path
from typing import TYPE_CHECKING
from unittest.mock import patch
from uuid import uuid4

import sqlalchemy as sa
import yaml
from alembic import command
from alembic.config import Config
from fastapi import FastAPI
from fastapi.testclient import TestClient
from jsonschema import Draft202012Validator

if TYPE_CHECKING:
    from main import Settings


class ApiTest(unittest.TestCase):
    settings: "Settings"
    app: FastAPI
    http: TestClient

    @classmethod
    def setUpClass(cls) -> None:
        stack = ExitStack()
        cls.addClassCleanup(stack.close)
        directory = stack.enter_context(tempfile.TemporaryDirectory())
        url = "sqlite:///" + (Path(directory) / "gita.db").as_posix()
        if postgres_url := os.getenv("TEST_POSTGRES_URL"):
            url = cls.isolated_postgres(stack, postgres_url)
        stack.enter_context(patch.dict(os.environ, DATABASE_URL=url))
        config = Config("alembic.ini")
        command.upgrade(config, "head")
        command.check(config)
        stack.callback(command.downgrade, config, "base")
        stack.enter_context(
            patch.object(sys, "path", [str(Path("apps/api").resolve()), *sys.path])
        )
        from main import Settings, create_app
        from seed import load_snapshot

        origin = os.getenv("TEST_CORS_ORIGIN", "https://reader.example.test")
        cls.settings = Settings(url, origins=(origin,), anonymous_limit=500)
        cls.app = create_app(cls.settings)
        data = json.loads(Path("data/gita.json").read_text(encoding="utf8"))
        if not load_snapshot(cls.app.state.engine, data) or load_snapshot(
            cls.app.state.engine, data
        ):
            raise AssertionError("Snapshot import must be repeatable")
        cls.http = stack.enter_context(TestClient(cls.app))

    @staticmethod
    def isolated_postgres(stack: ExitStack, url: str) -> str:
        database = sa.make_url(url)
        if database.get_backend_name() != "postgresql":
            raise ValueError("TEST_POSTGRES_URL must use PostgreSQL")
        server = sa.create_engine(database, isolation_level="AUTOCOMMIT")
        stack.callback(server.dispose)
        name = f"gitakosha_test_{uuid4().hex}"
        with server.connect() as connection:
            connection.exec_driver_sql(f'CREATE DATABASE "{name}"')

        def remove_test_database() -> None:
            with server.connect() as connection:
                connection.exec_driver_sql(f'DROP DATABASE "{name}"')

        stack.callback(remove_test_database)
        return database.set(database=name).render_as_string(hide_password=False)

    def test_public_contract(self) -> None:
        contract = yaml.safe_load(
            Path("contracts/openapi.yaml").read_text(encoding="utf8")
        )
        sample = {
            "chapter": "13",
            "verse": "13.1",
            "term": "dharma",
            "theme": "dharma-and-conflict",
        }
        components = contract["components"]
        web_paths = set(self.app.openapi()["paths"])
        self.assertEqual(
            web_paths,
            {path for path in contract["paths"] if not path.startswith("/admin/")},
        )
        for path, operations in contract["paths"].items():
            if not path.startswith("/admin/"):
                target = re.sub(r"\{(\w+)\}", lambda m: sample[m[1]], path)
                with self.subTest(path=path):
                    response = self.http.get(
                        target, params={"q": "dharma"} if path == "/v1/search" else {}
                    )
                    self.assertEqual(response.status_code, 200, response.text)
                    response_name = operations["get"]["responses"]["200"][
                        "$ref"
                    ].rsplit("/", 1)[1]
                    response_schema = components["responses"][response_name]["content"][
                        "application/json"
                    ]["schema"]
                    validator = Draft202012Validator(
                        {**response_schema, "components": components},
                        format_checker=Draft202012Validator.FORMAT_CHECKER,
                    )
                    validator.validate(response.json())
                    self.assertIsNone(response.json()["error"])

    def test_scalar_docs_use_versioned_contract(self) -> None:
        docs = self.http.get("/docs")
        self.assertEqual(docs.status_code, 200)
        self.assertIn("api-reference", docs.text)
        self.assertIn('data-url="/openapi.json"', docs.text)

        contract = self.http.get("/openapi.json")
        self.assertEqual(contract.status_code, 200)
        self.assertEqual(contract.json()["openapi"], "3.1.0")
        self.assertEqual(contract.json()["servers"], [{"url": "/"}])
        self.assertEqual(
            set(contract.json()["paths"]),
            set(yaml.safe_load(Path("contracts/openapi.yaml").read_text())["paths"]),
        )

    def test_prelude_pagination_and_errors(self) -> None:
        verse = self.http.get(
            "/v1/verses/13.1?include=translations,words,xrefs"
        ).json()["data"]
        self.assertEqual(verse["id"], "BG-13-001")
        self.assertIn("prakṛtiṃ puruṣaṃ caiva", verse["prelude"]["iast"])
        self.assertIn("unnumbered", verse["numbering_note"])
        first = self.http.get("/v1/chapters/13/verses?limit=1&fields=id").json()
        cursor = first["meta"]["pagination"]["nextCursor"]
        self.assertEqual(first["data"], [{"id": "BG-13-001"}])
        second = self.http.get(
            f"/v1/chapters/13/verses?limit=1&fields=id&cursor={cursor}"
        ).json()
        self.assertEqual(second["data"], [{"id": "BG-13-002"}])
        self.assertEqual(self.http.get("/v1/verses/13.35").status_code, 404)
        self.assertEqual(
            self.http.get("/v1/verses?limit=0").json()["error"]["code"], "INVALID_PARAM"
        )

    def test_search_and_etag(self) -> None:
        results = self.http.get("/v1/search", params={"q": "kṛṣṇa"})
        plain = self.http.get("/v1/search", params={"q": "krishna"})
        # The Sanskrit transliteration of ष is s after folding, with no h.
        folded = self.http.get("/v1/search", params={"q": "krsna"})
        self.assertTrue(results.json()["data"])
        self.assertTrue(plain.json()["data"])
        self.assertEqual(results.json()["data"], folded.json()["data"])
        self.assertTrue(self.http.get("/v1/search", params={"q": "धर्म"}).json()["data"])
        substring = self.http.get("/v1/search", params={"q": "ield of dharm"})
        self.assertIn("BG-01-001", [row["id"] for row in substring.json()["data"]])
        cached = self.http.get(
            "/v1/search",
            params={"q": "kṛṣṇa"},
            headers={"If-None-Match": results.headers["ETag"]},
        )
        self.assertEqual(cached.status_code, 304)
        self.assertEqual(cached.content, b"")

    def test_reference_search(self) -> None:
        for query, expected in (
            ("2.47", ["BG-02-047"]),
            ("bg-13-002", ["BG-13-002"]),
            ("13.2", ["BG-13-002", "BG-13-001"]),
            ("13.35", ["BG-13-034"]),
            ("13.36", []),
        ):
            with self.subTest(query=query):
                result = self.http.get("/v1/search", params={"q": query})
                self.assertEqual(result.status_code, 200, result.text)
                self.assertEqual([row["id"] for row in result.json()["data"]], expected)

    def test_reader_navigation_metadata(self) -> None:
        chapter = self.http.get("/v1/chapters/1").json()["data"]
        self.assertTrue(chapter["has_commentary"])
        result = self.http.get(
            "/v1/verses?chapter=1&limit=1&fields=id,translation_preview,has_commentary"
        )
        self.assertEqual(result.status_code, 200)
        verse = result.json()["data"][0]
        self.assertEqual(verse["id"], "BG-01-001")
        self.assertTrue(verse["has_commentary"])
        self.assertIn("gathered on Kurukṣetra", verse["translation_preview"])
        other = self.http.get("/v1/verses/13.1").json()["data"]
        self.assertFalse(other["has_commentary"])

    def test_browser_cors_preflight(self) -> None:
        headers = {
            "Access-Control-Request-Method": "GET",
            "Access-Control-Request-Headers": "x-client-id,x-client-version",
        }
        origin = self.settings.origins[0]
        allowed = self.http.options(
            "/v1/chapters", headers={**headers, "Origin": origin}
        )
        self.assertEqual(allowed.status_code, 200)
        self.assertEqual(allowed.headers["Access-Control-Allow-Origin"], origin)
        allowed_headers = allowed.headers["Access-Control-Allow-Headers"].lower()
        self.assertIn("x-client-id", allowed_headers)
        self.assertIn("x-client-version", allowed_headers)

        denied = self.http.options(
            "/v1/chapters",
            headers={**headers, "Origin": "https://unlisted.example.test"},
        )
        self.assertEqual(denied.status_code, 400)
        self.assertNotIn("Access-Control-Allow-Origin", denied.headers)

    def test_client_class_and_rate_limit(self) -> None:
        from main import create_app

        with TestClient(create_app(replace(self.settings, anonymous_limit=1))) as http:
            headers = {"X-Client-Id": "gita-web", "X-Client-Version": "1"}
            first = http.get("/v1/meta", headers=headers)
            self.assertEqual(first.json()["meta"]["clientClass"], "anonymous")
            self.assertEqual(http.get("/v1/meta", headers=headers).status_code, 429)
            official = http.get(
                "/v1/meta", headers={**headers, "Origin": self.settings.origins[0]}
            )
            self.assertEqual(official.json()["meta"]["clientClass"], "official")

    def test_registered_client_and_log(self) -> None:
        from models import metadata
        from sqlalchemy import select

        engine = self.app.state.engine
        clients = metadata.tables["api_clients"]
        logs = metadata.tables["request_logs"]
        key = "example-test-key"
        with engine.begin() as connection:
            connection.execute(
                clients.insert().values(
                    id="integration-test",
                    name="Integration test",
                    kind="registered",
                    key_hash=sha256(key.encode()).hexdigest(),
                    rate_limit_per_min=1,
                )
            )
        headers = {"X-API-Key": key}
        response = self.http.get("/v1/verses/2.47", headers=headers)
        self.assertEqual(response.json()["meta"]["clientClass"], "registered")
        self.assertEqual(response.headers["RateLimit-Remaining"], "0")
        self.assertEqual(self.http.get("/v1/meta", headers=headers).status_code, 429)
        with engine.connect() as connection:
            logged = connection.execute(
                select(logs).where(
                    logs.c.client_id == "integration-test",
                    logs.c.status == 200,
                )
            ).one()
        self.assertEqual(str(logged.request_id), response.headers["X-Request-Id"])
        self.assertEqual(logged.route, "/v1/verses/{verse}")
        self.assertRegex(logged.ip_hash, r"^[0-9a-f]{64}$")
