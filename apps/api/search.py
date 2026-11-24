import re
import unicodedata

import sqlalchemy as sa
from models import metadata
from sqlalchemy.engine import Connection
from sqlalchemy.sql import Select

index = metadata.tables["verse_search"]
verses = metadata.tables["verses"]
translations = metadata.tables["translations"]


def verse_reference(text: str) -> tuple[int, int, bool] | None:
    text = text.strip()
    dotted = re.fullmatch(r"([0-9]{1,2})\.([0-9]{1,3})", text)
    if dotted:
        return int(dotted[1]), int(dotted[2]), False
    canonical = re.fullmatch(r"BG-([0-9]{2})-([0-9]{3})", text, flags=re.IGNORECASE)
    if canonical:
        return int(canonical[1]), int(canonical[2]), True
    return None


def reference_rank(query: str):
    ref = verse_reference(query)
    return sa.case((verses.c.number == ref[1], 0), else_=1) if ref else sa.literal(0)


def fold(text: str) -> str:
    # Remove Latin accents while preserving Devanagari vowel signs.
    output: list[str] = []
    latin = False
    for character in unicodedata.normalize("NFD", text.casefold()):
        if unicodedata.category(character).startswith("M"):
            if not latin:
                output.append(character)
        else:
            latin = unicodedata.name(character, "").startswith("LATIN ")
            output.append(character)
    return unicodedata.normalize("NFC", "".join(output))


def rebuild(connection: Connection, documents: dict[str, str]) -> None:
    records = [
        {"verse_id": key, "document": fold(value)} for key, value in documents.items()
    ]
    if connection.dialect.name == "sqlite":
        connection.execute(sa.text("DELETE FROM verse_fts"))
        connection.execute(
            sa.text("INSERT INTO verse_fts VALUES (:verse_id, :document)"), records
        )
    else:
        connection.execute(index.delete())
        connection.execute(
            index.insert().values(
                doc=sa.func.to_tsvector("simple", sa.bindparam("document"))
            ),
            records,
        )


def matching_verses(connection: Connection, query: str) -> Select:
    ref = verse_reference(query)
    if ref is not None:
        chapter, number, canonical = ref
        condition = verses.c.number == number
        if chapter == 13 and not canonical:
            condition = sa.or_(condition, verses.c.alt_number_701 == number)
        return sa.select(verses.c.id).where(verses.c.chapter_id == chapter, condition)

    tokens = [""]
    for character in fold(query):
        if character.isalnum() or (
            tokens[-1] and unicodedata.category(character).startswith("M")
        ):
            tokens[-1] += character
        elif tokens[-1]:
            tokens.append("")
    terms = [token for token in tokens if token]
    if not terms:
        return sa.select(index.c.verse_id).where(sa.false())
    matches = full_text_matches(connection, terms)
    needle = query.strip()
    if len(needle) < 3:
        return sa.select(matches.subquery().c.verse_id)

    # The PostgreSQL baseline has trigram indexes for these substring matches.
    literal = needle.replace("!", "!!").replace("%", "!%").replace("_", "!_")
    pattern = f"%{literal}%"
    translated = sa.select(translations.c.verse_id).where(
        translations.c.body.ilike(pattern, escape="!")
    )
    substring = sa.select(verses.c.id).where(
        ~matches.exists(),
        sa.or_(verses.c.iast.ilike(pattern, escape="!"), verses.c.id.in_(translated)),
    )
    results = matches.union_all(substring).subquery()
    return sa.select(results.c.verse_id)


def full_text_matches(connection: Connection, terms: list[str]) -> Select:
    if connection.dialect.name == "sqlite":
        expression = " AND ".join(f'"{term}"*' for term in terms)
        table = sa.table("verse_fts", sa.column("verse_id"))
        return sa.select(table.c.verse_id).where(
            sa.text("verse_fts MATCH :expression").bindparams(expression=expression)
        )
    expression = " & ".join(f"{term}:*" for term in terms)
    return sa.select(index.c.verse_id).where(
        index.c.doc.op("@@")(sa.func.to_tsquery("simple", expression))
    )
