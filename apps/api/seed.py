import json
import os
import sys
from collections import defaultdict
from pathlib import Path
from typing import Any

from database import connect
from models import metadata
from search import rebuild
from sqlalchemy import select
from sqlalchemy.engine import Connection, Engine

SPEAKER_IDS = {
    "Śrī Kṛṣṇa": "krishna",
    "Arjuna": "arjuna",
    "Sañjaya": "sanjaya",
    "Dhṛtarāṣṭra": "dhritarashtra",
    "Duryodhana": "duryodhana",
    "Sañjaya / Arjuna": "sanjaya-arjuna",
    "Droṇācārya": "dronacharya",
    "Kaurava commanders": "kaurava-commanders",
    "Dhṛtarāṣṭra / Śrī Kṛṣṇa": "dhritarashtra-krishna",
}


def load_snapshot(engine: Engine, data: dict[str, Any]) -> bool:
    tables = metadata.tables
    with engine.begin() as connection:
        # Serialize first import so a second invocation sees the release marker.
        if connection.dialect.name == "sqlite":
            connection.exec_driver_sql("BEGIN IMMEDIATE")
        else:
            connection.exec_driver_sql(
                "LOCK TABLE data_releases IN SHARE ROW EXCLUSIVE MODE"
            )
        if (
            connection.scalar(select(tables["data_releases"].c.version).limit(1))
            is not None
        ):
            return False
        seed_content(connection, data)
    return True


def seed_content(connection: Connection, data: dict[str, Any]) -> None:
    rows: dict[str, list[dict[str, Any]]] = defaultdict(list)
    documents = {}
    for key, source in data["sources"].items():
        rows["sources"].append(
            dict(
                id=key,
                **{
                    field: source.get(field)
                    for field in ("title", "url", "license", "attribution")
                },
            )
        )
    for name, key in SPEAKER_IDS.items():
        rows["speakers"].append({"id": key, "name_iast": name, "name_en": name})
    for chapter in data["chapters"]:
        rows["chapters"].append(
            {
                "id": chapter["chapter"],
                "name_sa": chapter["sanskrit_name"],
                "name_iast": chapter["iast_name"],
                "name_en": chapter["english_name"],
                "summary": chapter.get("intro") or None,
                "verse_count": chapter["verse_count"],
            }
        )
    for verse in data["verses"]:
        key = verse["id"]
        prelude = verse.get("pre")
        rows["verses"].append(
            {
                "id": key,
                "chapter_id": verse["c"],
                "number": verse["v"],
                "global_no": verse["g"],
                "sanskrit": verse["sa"],
                "iast": verse["tr"],
                "speaker_id": SPEAKER_IDS[verse["spk"]],
                "listener_id": SPEAKER_IDS.get(verse.get("lst")),
                "status": "published",
                "alt_number_701": verse["v"] + 1 if verse["c"] == 13 else None,
                "numbering_note": verse.get("rn") or None,
                "prelude": (
                    {
                        "sanskrit": prelude["sa"],
                        "iast": prelude["tr"],
                        "translation": prelude["en"],
                    }
                    if prelude
                    else None
                ),
            }
        )
        add_verse_details(rows, verse)
        documents[key] = " ".join(
            [
                verse["sa"],
                verse["tr"],
                verse["spk"],
                verse.get("en", ""),
                verse.get("lit", ""),
            ]
            + ([prelude["sa"], prelude["tr"], prelude["en"]] if prelude else [])
        )
    for term in data["glossary"]:
        rows["glossary_terms"].append(
            {
                "id": term["id"],
                "sanskrit": term["sanskrit"],
                "iast": term["iast"],
                "meaning": term["short_meaning"],
            }
        )
        rows["glossary_verses"].extend(
            {"term_id": term["id"], "verse_id": key, "sort": i}
            for i, key in enumerate(term["key_verses"])
        )
    for theme in data["themes"]:
        rows["themes"].append(
            {
                "id": theme["id"],
                "title": theme["title"],
                "description": theme.get("description"),
            }
        )
        rows["theme_chapters"].extend(
            {"theme_id": theme["id"], "chapter_id": chapter}
            for chapter in theme["chapters"]
        )
        rows["theme_verses"].extend(
            {"theme_id": theme["id"], "verse_id": key, "sort": i}
            for i, key in enumerate(theme["key_verses"])
        )
    rows["popular_verses"].extend(
        {"verse_id": key, "label": label, "sort": i}
        for i, (key, label) in enumerate(data["popular"])
    )
    rows["data_releases"].append({"version": 1, "notes": "700-verse legacy snapshot"})
    rows["corrections"].extend(
        {
            "verse_id": row["id"],
            "field": row["field"],
            "was": row.get("was"),
            "now": row.get("now"),
            "reason": row.get("why"),
            "release_version": 1,
        }
        for row in data["audit_log"]
    )
    for table in metadata.sorted_tables:
        if rows[table.name]:
            connection.execute(table.insert(), rows[table.name])
    rebuild(connection, documents)


def add_verse_details(
    rows: dict[str, list[dict[str, Any]]], verse: dict[str, Any]
) -> None:
    key = verse["id"]
    source_record: dict[str, Any] = next(iter(verse.get("src", [])), {})
    source = source_record.get("r")
    for field, kind in (("rd", "contemporary"), ("lit", "literal"), ("en", "archive")):
        body = verse.get(field)
        if body:
            rows["translations"].append(
                {
                    "verse_id": key,
                    "language": "en",
                    "kind": kind,
                    "body": body,
                    "source_id": source if field == "en" else None,
                }
            )
    for position, word in enumerate(verse.get("wbw", []), 1):
        rows["word_analysis"].append(
            dict(
                verse_id=key,
                position=position,
                **{
                    field: word.get(field)
                    for field in (
                        "sanskrit",
                        "iast",
                        "root",
                        "grammar",
                        "pos",
                        "literal",
                        "contextual",
                    )
                },
            )
        )
    explanation = {
        target: verse[legacy]
        for target, legacy in (
            ("summary", "sum"),
            ("detail", "det"),
            ("practical", "pra"),
            ("concepts", "con"),
            ("misunderstandings", "mis"),
            ("reflections", "ref"),
        )
        if legacy in verse
    }
    if explanation:
        fields = (
            "summary",
            "detail",
            "practical",
            "concepts",
            "misunderstandings",
            "reflections",
        )
        rows["explanations"].append(
            dict(verse_id=key, **{field: explanation.get(field) for field in fields})
        )
    for commentary in verse.get("int", []):
        rows["commentaries"].append(
            dict(
                verse_id=key,
                **{
                    field: commentary.get(field)
                    for field in ("tradition", "commentator", "summary")
                },
            )
        )
    refs = {
        (ref["target_id"], ref["relationship"]): ref.get("note")
        for ref in verse.get("xr", [])
    }
    rows["cross_references"].extend(
        {
            "from_verse": key,
            "to_verse": target,
            "relationship": relationship,
            "note": note,
        }
        for (target, relationship), note in refs.items()
    )


if __name__ == "__main__":
    path = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("data/gita.json")
    engine = connect(os.environ["DATABASE_URL"])
    try:
        imported = load_snapshot(engine, json.loads(path.read_text(encoding="utf8")))
        print("Imported release 1" if imported else "Database already has a release")
    finally:
        engine.dispose()
