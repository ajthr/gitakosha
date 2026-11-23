import json
import tempfile
import unittest
from pathlib import Path

from import_legacy import extract, import_data
from validate_data import check_text, validate


class ImportTest(unittest.TestCase):
    def test_extraction(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            html = Path(directory) / "input.html"
            html.write_text(
                'const DATA = {"verses":[]}; throw Error();', encoding="utf8"
            )
            self.assertEqual(extract(html), {"verses": []})
            html.write_text("const DATA = run();", encoding="utf8")
            with self.assertRaises(ValueError):
                extract(html)

    def test_transliteration(self) -> None:
        check_text("sample", {"sa": "धर्मक्षेत्रे ।", "tr": "dharmakṣetre |"})
        with self.assertRaises(ValueError):
            check_text("sample", {"sa": "धर्मक्षेत्रे ।", "tr": "dharmakṣetra |"})


@unittest.skipUnless(Path("data/gita.json").exists(), "snapshot pending")
class SnapshotTest(unittest.TestCase):
    def test_repeatable_import(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            html = Path(directory) / "input.html"
            output = Path(directory) / "out.json"
            snapshot = Path("data/gita.json").read_text(encoding="utf8")
            html.write_text("const DATA = " + snapshot, encoding="utf8")
            for _ in range(2):
                import_data(html, output)
                self.assertEqual(output.read_text(encoding="utf8"), snapshot)

    def test_corruption(self) -> None:
        for field, value in [
            ("id", "BG-01-002"),
            ("g", 0),
            ("spk", "unknown"),
            ("tr", "bad"),
            ("xr", [{"target_id": "BG-99-001"}]),
            ("src", [{"r": "missing"}]),
        ]:
            with self.subTest(field=field):
                data = json.loads(Path("data/gita.json").read_text(encoding="utf8"))
                data["verses"][0][field] = value
                with self.assertRaises(ValueError):
                    validate(data)

    def test_prelude(self) -> None:
        data = json.loads(Path("data/gita.json").read_text(encoding="utf8"))
        next(row for row in data["verses"] if row["id"] == "BG-13-001").pop("pre")
        with self.assertRaises(ValueError):
            validate(data)
