"""Extract the embedded JSON without executing any JavaScript."""

import argparse
import json
import re
from pathlib import Path
from typing import Any

from validate_data import validate


def extract(path: Path) -> dict[str, Any]:
    html = path.read_text(encoding="utf8")
    match = re.search(r"\bconst\s+DATA\s*=\s*", html)
    if not match:
        raise ValueError("Missing DATA declaration")
    data, _ = json.JSONDecoder().raw_decode(html, match.end())
    if not isinstance(data, dict) or "verses" not in data:
        raise ValueError("Expected a verse dataset")
    return data


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("html", type=Path)
    parser.add_argument("--output", type=Path, default=Path("data/gita.json"))
    args = parser.parse_args()
    import_data(args.html, args.output)


def import_data(html: Path, output: Path) -> None:
    data = extract(html)
    validate(data)
    output.write_text(
        json.dumps(data, ensure_ascii=False, indent=2) + "\n",
        encoding="utf8",
        newline="\n",
    )


if __name__ == "__main__":
    main()
