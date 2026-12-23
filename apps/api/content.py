import re
from collections.abc import Iterator
from datetime import date
from typing import Annotated, Any

import sqlalchemy as sa
from fastapi import APIRouter, Depends, Path, Query, Request
from models import metadata
from protocol import ApiError, reply
from search import matching_verses, reference_rank
from sqlalchemy.engine import Connection

router = APIRouter(prefix="/v1")
tables = metadata.tables
verses = tables["verses"]
chapters = tables["chapters"]
chapter_number = Annotated[int, Path(ge=1, le=18)]
page_limit = Annotated[int, Query(ge=1, le=200)]
speaker_groups = {
    "krishna": ("krishna",),
    "arjuna": ("arjuna", "sanjaya-arjuna"),
    "sanjaya": ("sanjaya", "sanjaya-arjuna", "duryodhana"),
    "dhritarashtra": ("dhritarashtra",),
}


def connection(request: Request) -> Iterator[Connection]:
    with request.app.state.engine.connect() as conn:
        yield conn


DB = Annotated[Connection, Depends(connection)]


def rows(db: Connection, query) -> list[dict[str, Any]]:
    return [dict(row) for row in db.execute(query).mappings()]


def one(db: Connection, query, label: str) -> dict[str, Any]:
    row = db.execute(query).mappings().first()
    if row is None:
        raise ApiError(404, "NOT_FOUND", f"{label} was not found")
    return dict(row)


def selected(table: str, column: str, value: Any, order: str):
    source = tables[table]
    return sa.select(source).where(source.c[column] == value).order_by(source.c[order])


def published():
    translation = tables["translations"]
    preview = (
        sa.select(sa.func.substr(translation.c.body, 1, 140))
        .where(translation.c.verse_id == verses.c.id, translation.c.language == "en")
        .order_by(
            sa.case(
                (translation.c.kind == "contemporary", 0),
                (translation.c.kind == "archive", 1),
                else_=2,
            ),
            translation.c.id,
        )
        .limit(1)
        .correlate(verses)
        .scalar_subquery()
    )
    return sa.select(
        *(column for column in verses.c if column.name not in {"status", "updated_at"}),
        preview.label("translation_preview"),
        has_commentary().label("has_commentary"),
    ).where(verses.c.status == "published")


def has_commentary():
    return sa.or_(
        *(
            sa.select(table.c.verse_id)
            .where(table.c.verse_id == verses.c.id)
            .correlate(verses)
            .exists()
            for table in (
                tables["word_analysis"],
                tables["explanations"],
                tables["commentaries"],
            )
        )
    )


def chapter_summaries():
    analysed = (
        sa.select(verses.c.id)
        .where(
            verses.c.chapter_id == chapters.c.id,
            verses.c.status == "published",
            has_commentary(),
        )
        .correlate(chapters)
        .exists()
    )
    return sa.select(chapters, analysed.label("has_commentary"))


def projection(data: list[dict[str, Any]], fields: str | None):
    if fields is None:
        return data
    wanted = {field.strip() for field in fields.split(",")}
    if not wanted or not wanted <= {
        column.name for column in published().selected_columns
    }:
        raise ApiError(400, "INVALID_PARAM", "Unknown verse field")
    return [{key: item[key] for key in item if key in wanted} for item in data]


def page(db: Connection, query, order, cursor: str | None, limit: int):
    offset = 0
    if cursor is not None:
        if not re.fullmatch(r"[0-9]{1,16}", cursor):
            raise ApiError(400, "INVALID_PARAM", "Invalid cursor")
        offset = int(cursor)
    data = rows(db, query.where(order > offset).order_by(order).limit(limit + 1))
    next_cursor = str(data[limit - 1][order.name]) if len(data) > limit else None
    return data[:limit], {"nextCursor": next_cursor, "limit": limit}


@router.get("/meta")
def meta(request: Request, db: DB):
    return reply(
        request,
        {
            "name": "Gitakosha",
            "chapterCount": db.scalar(sa.select(sa.func.count()).select_from(chapters)),
            "verseCount": db.scalar(
                sa.select(sa.func.count()).select_from(published().subquery())
            ),
            "license": "Source-specific terms apply",
            "sources": rows(
                db, sa.select(tables["sources"]).order_by(tables["sources"].c.id)
            ),
        },
    )


@router.get("/chapters")
def list_chapters(request: Request, db: DB):
    return reply(request, rows(db, chapter_summaries().order_by(chapters.c.id)))


@router.get("/chapters/{chapter}")
def get_chapter(request: Request, db: DB, chapter: chapter_number):
    return reply(
        request, one(db, chapter_summaries().where(chapters.c.id == chapter), "Chapter")
    )


@router.get("/chapters/{chapter}/verses")
def list_chapter_verses(
    request: Request,
    db: DB,
    chapter: chapter_number,
    fields: str | None = None,
    cursor: str | None = None,
    limit: page_limit = 50,
):
    one(db, selected("chapters", "id", chapter, "id"), "Chapter")
    data, pagination = page(
        db,
        published().where(verses.c.chapter_id == chapter),
        verses.c.global_no,
        cursor,
        limit,
    )
    return reply(request, projection(data, fields), pagination=pagination)


@router.get("/verses")
def list_verses(
    request: Request,
    db: DB,
    speaker: str | None = None,
    chapter: Annotated[int | None, Query(ge=1, le=18)] = None,
    term: Annotated[str | None, Query(min_length=2, max_length=200)] = None,
    cursor: str | None = None,
    limit: page_limit = 50,
    fields: str | None = None,
):
    query = published()
    if speaker is not None:
        if speaker not in speaker_groups:
            raise ApiError(400, "INVALID_PARAM", "Unknown speaker")
        query = query.where(verses.c.speaker_id.in_(speaker_groups[speaker]))
    if chapter is not None:
        query = query.where(verses.c.chapter_id == chapter)
    if term is not None:
        query = query.where(verses.c.id.in_(matching_verses(db, term)))
    data, pagination = page(db, query, verses.c.global_no, cursor, limit)
    return reply(request, projection(data, fields), pagination=pagination)


def verse_details(db: Connection, row: dict[str, Any], includes: set[str], lang: str):
    key = row["id"]
    if "translations" in includes:
        translation = tables["translations"]
        source = tables["sources"]
        row["translations"] = rows(
            db,
            sa.select(
                translation.c.language,
                translation.c.kind,
                translation.c.body,
                translation.c.source_id,
                source.c.license,
                source.c.attribution,
            )
            .select_from(translation.outerjoin(source))
            .where(translation.c.verse_id == key, translation.c.language == lang)
            .order_by(translation.c.kind, translation.c.id),
        )
    if "words" in includes:
        row["words"] = rows(db, selected("word_analysis", "verse_id", key, "position"))
    if "explanation" in includes:
        explanation = rows(db, selected("explanations", "verse_id", key, "verse_id"))
        row["explanation"] = explanation[0] if explanation else None
    if "commentaries" in includes:
        row["commentaries"] = rows(db, selected("commentaries", "verse_id", key, "id"))
    if "xrefs" in includes:
        refs = tables["cross_references"]
        row["xrefs"] = rows(
            db,
            sa.select(refs)
            .where(refs.c.from_verse == key)
            .order_by(refs.c.to_verse, refs.c.relationship),
        )
    return row


@router.get("/verses/{verse}")
def get_verse(
    request: Request,
    db: DB,
    verse: str,
    include: str | None = None,
    lang: Annotated[str, Query(pattern="^[a-z]{2}$")] = "en",
):
    dotted = re.fullmatch(r"([0-9]{1,2})\.([0-9]{1,3})", verse)
    if dotted:
        verse = f"BG-{int(dotted[1]):02d}-{int(dotted[2]):03d}"
    includes = (
        {field.strip() for field in include.split(",")}
        if include is not None
        else {"translations"}
    )
    if not includes <= {
        "translations",
        "words",
        "explanation",
        "commentaries",
        "xrefs",
    }:
        raise ApiError(400, "INVALID_PARAM", "Unknown verse expansion")
    row = one(db, published().where(verses.c.id == verse), "Verse")
    return reply(request, verse_details(db, row, includes, lang))


@router.get("/search")
def search(
    request: Request,
    db: DB,
    q: Annotated[str, Query(min_length=2, max_length=200)],
    limit: page_limit = 50,
):
    data = rows(
        db,
        published()
        .where(verses.c.id.in_(matching_verses(db, q)))
        .order_by(reference_rank(q), verses.c.global_no)
        .limit(limit),
    )
    return reply(request, data)


@router.get("/verse-of-the-day")
def verse_of_the_day(request: Request, db: DB, date: date | None = None):
    day = date or request.state.today
    count = (
        db.scalar(sa.select(sa.func.count()).select_from(published().subquery())) or 0
    )
    if not count:
        raise ApiError(404, "NOT_FOUND", "No verses have been published")
    row = one(
        db,
        published()
        .order_by(verses.c.global_no)
        .offset(day.toordinal() % count)
        .limit(1),
        "Verse",
    )
    return reply(request, verse_details(db, row, {"translations"}, "en"))


@router.get("/popular")
def popular(request: Request, db: DB):
    table = tables["popular_verses"]
    return reply(
        request,
        rows(
            db,
            sa.select(table)
            .join(verses)
            .where(verses.c.status == "published")
            .order_by(table.c.sort, table.c.verse_id),
        ),
    )


def glossary(db: Connection, term: str | None = None):
    table = tables["glossary_terms"]
    terms = rows(
        db,
        sa.select(table).where(table.c.id == term)
        if term
        else sa.select(table).order_by(table.c.id),
    )
    for item in terms:
        item["key_verses"] = [
            row["verse_id"]
            for row in rows(
                db, selected("glossary_verses", "term_id", item["id"], "sort")
            )
        ]
    return terms


@router.get("/glossary")
def list_glossary(request: Request, db: DB):
    return reply(request, glossary(db))


@router.get("/glossary/{term}")
def get_term(request: Request, db: DB, term: str):
    terms = glossary(db, term)
    if not terms:
        raise ApiError(404, "NOT_FOUND", "Glossary term was not found")
    return reply(request, terms[0])


def themes(db: Connection, theme: str | None = None):
    table = tables["themes"]
    entries = rows(
        db,
        sa.select(table).where(table.c.id == theme)
        if theme
        else sa.select(table).order_by(table.c.id),
    )
    for item in entries:
        item["chapters"] = [
            row["chapter_id"]
            for row in rows(
                db, selected("theme_chapters", "theme_id", item["id"], "chapter_id")
            )
        ]
        item["key_verses"] = [
            row["verse_id"]
            for row in rows(
                db, selected("theme_verses", "theme_id", item["id"], "sort")
            )
        ]
    return entries


@router.get("/themes")
def list_themes(request: Request, db: DB):
    return reply(request, themes(db))


@router.get("/themes/{theme}")
def get_theme(request: Request, db: DB, theme: str):
    entries = themes(db, theme)
    if not entries:
        raise ApiError(404, "NOT_FOUND", "Theme was not found")
    return reply(request, entries[0])


@router.get("/sources")
def sources(request: Request, db: DB):
    table = tables["sources"]
    return reply(request, rows(db, sa.select(table).order_by(table.c.id)))


@router.get("/corrections")
def corrections(request: Request, db: DB, cursor: str | None = None):
    table = tables["corrections"]
    data, pagination = page(db, sa.select(table), table.c.id, cursor, 50)
    return reply(request, data, pagination=pagination)
