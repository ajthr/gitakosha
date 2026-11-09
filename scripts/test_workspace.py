import json
import unittest
from pathlib import Path


class WorkspaceTest(unittest.TestCase):
    def test_packages(self) -> None:
        workspace = Path("pnpm-workspace.yaml").read_text()
        for path in ("apps/web", "apps/admin", "packages/theme", "packages/api-client"):
            package = json.loads((Path(path) / "package.json").read_text())
            self.assertEqual(package["name"], Path(path).name)
            self.assertTrue(package["private"])
            self.assertTrue(path in workspace or f"{Path(path).parent}/*" in workspace)

    def test_layout(self) -> None:
        for path in ("apps/api", "contracts", "db", "design", "infra", "docs", "data"):
            self.assertTrue(Path(path).is_dir(), path)
        self.assertTrue(Path("apps/android/settings.gradle.kts").is_file())
