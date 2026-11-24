import re
import unittest
from pathlib import Path

import yaml


class ContractTest(unittest.TestCase):
    def test_operations_and_references(self) -> None:
        source = Path("contracts/openapi.yaml").read_text(encoding="utf8")
        api = yaml.safe_load(source)
        ids = []
        for route, methods in api["paths"].items():
            self.assertTrue(
                route == "/healthz" or route.startswith(("/v1/", "/admin/v1/"))
            )
            for method in methods.values():
                ids.append(method["operationId"])
        self.assertEqual(len(set(ids)), len(ids))
        for ref in re.findall(r"#/([\w/]+)", source):
            node = api
            for key in ref.split("/"):
                node = node[key]
