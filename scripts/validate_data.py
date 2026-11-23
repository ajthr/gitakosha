import json
import re
from collections import Counter
from pathlib import Path
from typing import Any

CONSONANTS = dict(
    zip(
        "कखगघङचछजझञटठडढणतथदधनपफबभमयरलवशषसह",
        [
            "k",
            "kh",
            "g",
            "gh",
            "ṅ",
            "c",
            "ch",
            "j",
            "jh",
            "ñ",
            "ṭ",
            "ṭh",
            "ḍ",
            "ḍh",
            "ṇ",
            "t",
            "th",
            "d",
            "dh",
            "n",
            "p",
            "ph",
            "b",
            "bh",
            "m",
            "y",
            "r",
            "l",
            "v",
            "ś",
            "ṣ",
            "s",
            "h",
        ],
        strict=True,
    )
)
SIGNS = dict(
    zip(
        "ािीुूृॄेैोौ्",
        ["ā", "i", "ī", "u", "ū", "ṛ", "ṝ", "e", "ai", "o", "au", ""],
        strict=True,
    )
)
OTHER = dict(
    zip(
        "अआइईउऊऋएऐओंँःऽॐ",
        ["a", "ā", "i", "ī", "u", "ū", "ṛ", "e", "ai", "o", "ṃ", "ṃ", "ḥ", "'", "oṃ"],
        strict=True,
    )
)


def romanize(text: str) -> str:
    out = ""
    for i, char in enumerate(text):
        if char in CONSONANTS:
            out += CONSONANTS[char]
            if text[i + 1 : i + 2] not in SIGNS:
                out += "a"
        elif char in SIGNS:
            out += SIGNS[char]
        elif char in OTHER:
            out += OTHER[char]
        elif char not in "।॥-०१२३४५६७८९" and not char.isspace():
            raise ValueError(char)
    return out


def normalize(text: str) -> str:
    return re.sub(r"[\s|0-9-]", "", text.lower().replace("’", "'").replace("ṁ", "ṃ"))


COUNTS = [47, 72, 43, 42, 29, 47, 30, 28, 34, 42, 55, 20, 34, 27, 20, 24, 28, 78]
VARIANTS = json.loads(
    Path(__file__).with_name("reading_variants.json").read_text(encoding="utf8")
)


def require(condition: bool, message: str) -> None:
    if not condition:
        raise ValueError(message)


def check_text(key: str, row: dict[str, Any]) -> None:
    text = romanize(row["sa"])
    for pos, old, new in reversed(VARIANTS.get(key, [])):
        require(text.startswith(old, pos), key + " unexpected Sanskrit reading")
        text = text[:pos] + new + text[pos + len(old) :]
    require(bool(text) and text == normalize(row["tr"]), key + " IAST mismatch")


def validate(data: dict[str, Any]) -> None:
    chapters = data["chapters"]
    require(
        [(x["chapter"], x["verse_count"]) for x in chapters]
        == list(enumerate(COUNTS, 1)),
        "chapter counts",
    )
    last = 0
    for chapter, count in zip(chapters, COUNTS, strict=True):
        require(
            (
                chapter["first_global_id"],
                chapter["last_global_id"],
                chapter["expected_700"],
            )
            == (last + 1, last + count, count),
            "chapter range",
        )
        last += count
    expected = [
        (c, n) for c, count in enumerate(COUNTS, 1) for n in range(1, count + 1)
    ]
    verses = data["verses"]
    require(len(verses) == 700, "verse count")
    ids = {f"BG-{c:02}-{n:03}" for c, n in expected}
    refs: set[str] = set()
    speakers: Counter[str] = Counter()
    for g, ((c, n), row) in enumerate(zip(expected, verses, strict=True), 1):
        key = f"BG-{c:02}-{n:03}"
        require(
            (row["id"], row["c"], row["v"], row["g"]) == (key, c, n, g),
            key + " numbering",
        )
        require(row["r700"] == f"{c}.{n}", key + " reference")
        check_text(key, row)
        pre = row.get("pre")
        require(bool(pre) == (key == "BG-13-001"), key + " prelude")
        if pre:
            require(
                "prakṛtiṃ puruṣaṃ caiva" in pre["tr"] and "unnumbered" in row["rn"],
                key + " note",
            )
            check_text("prelude", pre)
        for part in [row, pre or {}]:
            refs.update(x["target_id"] for x in part.get("xr", []))
            for source in part.get("src", []):
                require(source["r"] in data["sources"], key + " source")
        for name in row["spk"].split(" / "):
            speakers["Sañjaya" if name == "Duryodhana" else name] += 1
    require(
        speakers
        == {
            "Śrī Kṛṣṇa": 574,
            "Arjuna": 85,
            "Sañjaya": 41,
            "Dhṛtarāṣṭra": 1,
        },
        str(speakers),
    )
    for item in data["themes"] + data["glossary"]:
        refs.update(item["key_verses"])
        require(set(item.get("chapters", [])) <= set(range(1, 19)), "chapter reference")
    refs.update(item[0] for item in data["popular"])
    refs.update(item["id"] for item in data["audit_log"])
    require(refs <= ids, f"dangling references {refs - ids}")


if __name__ == "__main__":
    validate(json.loads(Path("data/gita.json").read_text(encoding="utf8")))
    print("Validated 700 verses in 18 chapters")
