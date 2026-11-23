import sqlalchemy as sa
from sqlalchemy.dialects import postgresql as pg
from sqlalchemy.ext.compiler import compiles
from sqlalchemy.sql.functions import FunctionElement


class array_default(FunctionElement):
    inherit_cache = True


@compiles(array_default)
def empty_json(element, compiler, **kw):
    return "'[]'"


@compiles(array_default, "postgresql")
def empty_array(element, compiler, **kw):
    return "'{}'"


metadata = sa.MetaData()
review_status = sa.Enum(
    "draft", "reviewed", "published", name="review_status", create_constraint=True
)
translation_kind = sa.Enum(
    "contemporary",
    "literal",
    "archive",
    name="translation_kind",
    create_constraint=True,
)
client_kind = sa.Enum(
    "official", "registered", name="client_kind", create_constraint=True
)
admin_role = sa.Enum(
    "owner", "editor", "viewer", name="admin_role", create_constraint=True
)
sources = sa.Table(
    "sources",
    metadata,
    sa.Column("id", sa.Text, primary_key=True),
    sa.Column("title", sa.Text, nullable=False),
    sa.Column("url", sa.Text),
    sa.Column("license", sa.Text),
    sa.Column("attribution", sa.Text),
)
speakers = sa.Table(
    "speakers",
    metadata,
    sa.Column("id", sa.Text, primary_key=True),
    sa.Column("name_iast", sa.Text, nullable=False),
    sa.Column("name_en", sa.Text, nullable=False),
)
chapters = sa.Table(
    "chapters",
    metadata,
    sa.Column("id", sa.SmallInteger, primary_key=True),
    sa.Column("name_sa", sa.Text, nullable=False),
    sa.Column("name_iast", sa.Text, nullable=False),
    sa.Column("name_en", sa.Text, nullable=False),
    sa.Column("summary", sa.Text),
    sa.Column("verse_count", sa.SmallInteger, nullable=False),
    sa.CheckConstraint("id BETWEEN 1 AND 18"),
)
verses = sa.Table(
    "verses",
    metadata,
    sa.Column("id", sa.Text, primary_key=True),
    sa.Column(
        "chapter_id", sa.SmallInteger, sa.ForeignKey("chapters.id"), nullable=False
    ),
    sa.Column("number", sa.SmallInteger, nullable=False),
    sa.Column("global_no", sa.SmallInteger, nullable=False, unique=True),
    sa.Column("sanskrit", sa.Text, nullable=False),
    sa.Column("iast", sa.Text, nullable=False),
    sa.Column("speaker_id", sa.Text, sa.ForeignKey("speakers.id")),
    sa.Column("listener_id", sa.Text, sa.ForeignKey("speakers.id")),
    sa.Column("alt_number_701", sa.SmallInteger),
    sa.Column("numbering_note", sa.Text),
    sa.Column("prelude", sa.JSON().with_variant(pg.JSONB(), "postgresql")),
    sa.Column("status", review_status, nullable=False, server_default="draft"),
    sa.Column(
        "updated_at",
        sa.DateTime(timezone=True),
        nullable=False,
        server_default=sa.func.now(),
    ),
    sa.UniqueConstraint("chapter_id", "number"),
    sa.CheckConstraint("id GLOB 'BG-[0-9][0-9]-[0-9][0-9][0-9]'").ddl_if(
        dialect="sqlite"
    ),
    sa.CheckConstraint("id ~ '^BG-[0-9]{2}-[0-9]{3}$'").ddl_if(dialect="postgresql"),
)
translations = sa.Table(
    "translations",
    metadata,
    sa.Column(
        "id", sa.BigInteger().with_variant(sa.Integer, "sqlite"), primary_key=True
    ),
    sa.Column(
        "verse_id",
        sa.Text,
        sa.ForeignKey("verses.id", ondelete="CASCADE"),
        nullable=False,
    ),
    sa.Column("language", sa.CHAR(2), nullable=False, server_default="en"),
    sa.Column("kind", translation_kind, nullable=False),
    sa.Column("source_id", sa.Text, sa.ForeignKey("sources.id")),
    sa.Column("body", sa.Text, nullable=False),
    sa.UniqueConstraint("verse_id", "language", "kind", "source_id"),
)
word_analysis = sa.Table(
    "word_analysis",
    metadata,
    sa.Column(
        "verse_id",
        sa.Text,
        sa.ForeignKey("verses.id", ondelete="CASCADE"),
        nullable=False,
    ),
    sa.Column("position", sa.SmallInteger, nullable=False),
    sa.Column("sanskrit", sa.Text, nullable=False),
    sa.Column("iast", sa.Text, nullable=False),
    sa.Column("root", sa.Text),
    sa.Column("grammar", sa.Text),
    sa.Column("pos", sa.Text),
    sa.Column("literal", sa.Text),
    sa.Column("contextual", sa.Text),
    sa.PrimaryKeyConstraint("verse_id", "position"),
)
explanations = sa.Table(
    "explanations",
    metadata,
    sa.Column(
        "verse_id",
        sa.Text,
        sa.ForeignKey("verses.id", ondelete="CASCADE"),
        primary_key=True,
    ),
    sa.Column("summary", sa.Text),
    sa.Column("detail", sa.Text),
    sa.Column("practical", sa.Text),
    sa.Column(
        "concepts",
        sa.JSON().with_variant(pg.ARRAY(sa.Text), "postgresql"),
        server_default=array_default(),
    ),
    sa.Column(
        "misunderstandings",
        sa.JSON().with_variant(pg.ARRAY(sa.Text), "postgresql"),
        server_default=array_default(),
    ),
    sa.Column(
        "reflections",
        sa.JSON().with_variant(pg.ARRAY(sa.Text), "postgresql"),
        server_default=array_default(),
    ),
)
commentaries = sa.Table(
    "commentaries",
    metadata,
    sa.Column(
        "id", sa.BigInteger().with_variant(sa.Integer, "sqlite"), primary_key=True
    ),
    sa.Column(
        "verse_id",
        sa.Text,
        sa.ForeignKey("verses.id", ondelete="CASCADE"),
        nullable=False,
    ),
    sa.Column("tradition", sa.Text, nullable=False),
    sa.Column("commentator", sa.Text, nullable=False),
    sa.Column("summary", sa.Text, nullable=False),
    sa.Column("source_id", sa.Text, sa.ForeignKey("sources.id")),
)
cross_references = sa.Table(
    "cross_references",
    metadata,
    sa.Column(
        "from_verse",
        sa.Text,
        sa.ForeignKey("verses.id", ondelete="CASCADE"),
        nullable=False,
    ),
    sa.Column(
        "to_verse",
        sa.Text,
        sa.ForeignKey("verses.id", ondelete="CASCADE"),
        nullable=False,
    ),
    sa.Column("relationship", sa.Text, nullable=False),
    sa.Column("note", sa.Text),
    sa.PrimaryKeyConstraint("from_verse", "to_verse", "relationship"),
)
glossary_terms = sa.Table(
    "glossary_terms",
    metadata,
    sa.Column("id", sa.Text, primary_key=True),
    sa.Column("sanskrit", sa.Text, nullable=False),
    sa.Column("iast", sa.Text, nullable=False),
    sa.Column("meaning", sa.Text, nullable=False),
)
glossary_verses = sa.Table(
    "glossary_verses",
    metadata,
    sa.Column(
        "term_id", sa.Text, sa.ForeignKey("glossary_terms.id", ondelete="CASCADE")
    ),
    sa.Column("verse_id", sa.Text, sa.ForeignKey("verses.id", ondelete="CASCADE")),
    sa.Column("sort", sa.SmallInteger, nullable=False, server_default="0"),
    sa.PrimaryKeyConstraint("term_id", "verse_id"),
)
themes = sa.Table(
    "themes",
    metadata,
    sa.Column("id", sa.Text, primary_key=True),
    sa.Column("title", sa.Text, nullable=False),
    sa.Column("description", sa.Text),
)
theme_chapters = sa.Table(
    "theme_chapters",
    metadata,
    sa.Column("theme_id", sa.Text, sa.ForeignKey("themes.id", ondelete="CASCADE")),
    sa.Column("chapter_id", sa.SmallInteger, sa.ForeignKey("chapters.id")),
    sa.PrimaryKeyConstraint("theme_id", "chapter_id"),
)
theme_verses = sa.Table(
    "theme_verses",
    metadata,
    sa.Column("theme_id", sa.Text, sa.ForeignKey("themes.id", ondelete="CASCADE")),
    sa.Column("verse_id", sa.Text, sa.ForeignKey("verses.id")),
    sa.Column("sort", sa.SmallInteger, server_default="0"),
    sa.PrimaryKeyConstraint("theme_id", "verse_id"),
)
popular_verses = sa.Table(
    "popular_verses",
    metadata,
    sa.Column("verse_id", sa.Text, sa.ForeignKey("verses.id"), primary_key=True),
    sa.Column("label", sa.Text, nullable=False),
    sa.Column("sort", sa.SmallInteger, server_default="0"),
)
verse_search = sa.Table(
    "verse_search",
    metadata,
    sa.Column(
        "verse_id",
        sa.Text,
        sa.ForeignKey("verses.id", ondelete="CASCADE"),
        primary_key=True,
    ),
    sa.Column(
        "doc", sa.Text().with_variant(pg.TSVECTOR(), "postgresql"), nullable=False
    ),
)
data_releases = sa.Table(
    "data_releases",
    metadata,
    sa.Column("version", sa.Integer, primary_key=True),
    sa.Column(
        "published_at",
        sa.DateTime(timezone=True),
        nullable=False,
        server_default=sa.func.now(),
    ),
    sa.Column("notes", sa.Text),
    sa.Column("schema_version", sa.SmallInteger, nullable=False, server_default="1"),
)
corrections = sa.Table(
    "corrections",
    metadata,
    sa.Column(
        "id", sa.BigInteger().with_variant(sa.Integer, "sqlite"), primary_key=True
    ),
    sa.Column("verse_id", sa.Text, sa.ForeignKey("verses.id"), nullable=False),
    sa.Column("field", sa.Text, nullable=False),
    sa.Column("was", sa.Text),
    sa.Column("now", sa.Text),
    sa.Column("reason", sa.Text),
    sa.Column("release_version", sa.Integer, sa.ForeignKey("data_releases.version")),
    sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.func.now()),
)
revisions = sa.Table(
    "revisions",
    metadata,
    sa.Column(
        "id", sa.BigInteger().with_variant(sa.Integer, "sqlite"), primary_key=True
    ),
    sa.Column("entity", sa.Text, nullable=False),
    sa.Column("entity_id", sa.Text, nullable=False),
    sa.Column("admin_id", sa.BigInteger),
    sa.Column("before", sa.JSON().with_variant(pg.JSONB(), "postgresql")),
    sa.Column("after", sa.JSON().with_variant(pg.JSONB(), "postgresql")),
    sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.func.now()),
)
admin_users = sa.Table(
    "admin_users",
    metadata,
    sa.Column(
        "id", sa.BigInteger().with_variant(sa.Integer, "sqlite"), primary_key=True
    ),
    sa.Column("email", sa.Text, nullable=False, unique=True),
    sa.Column("password_hash", sa.Text, nullable=False),
    sa.Column("role", admin_role, nullable=False, server_default="editor"),
    sa.Column("totp_secret", sa.Text),
    sa.Column("active", sa.Boolean, server_default=sa.true()),
    sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.func.now()),
)
api_clients = sa.Table(
    "api_clients",
    metadata,
    sa.Column("id", sa.Text, primary_key=True),
    sa.Column("name", sa.Text, nullable=False),
    sa.Column("kind", client_kind, nullable=False),
    sa.Column("contact_email", sa.Text),
    sa.Column("key_prefix", sa.Text),
    sa.Column("key_hash", sa.Text),
    sa.Column(
        "allowed_origins",
        sa.JSON().with_variant(pg.ARRAY(sa.Text), "postgresql"),
        server_default=array_default(),
    ),
    sa.Column("rate_limit_per_min", sa.Integer, nullable=False, server_default="120"),
    sa.Column("active", sa.Boolean, server_default=sa.true()),
    sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.func.now()),
    sa.Column("last_seen_at", sa.DateTime(timezone=True)),
)
request_logs = sa.Table(
    "request_logs",
    metadata,
    sa.Column("id", sa.BigInteger().with_variant(sa.Integer, "sqlite"), sa.Identity()),
    sa.Column(
        "ts", sa.DateTime(timezone=True), nullable=False, server_default=sa.func.now()
    ),
    sa.Column("request_id", sa.Uuid, nullable=False),
    sa.Column("client_id", sa.Text),
    sa.Column("client_class", sa.Text, nullable=False),
    sa.Column("client_version", sa.Text),
    sa.Column("method", sa.Text, nullable=False),
    sa.Column("route", sa.Text, nullable=False),
    sa.Column("status", sa.SmallInteger, nullable=False),
    sa.Column("latency_ms", sa.Integer, nullable=False),
    sa.Column("cache_hit", sa.Boolean),
    sa.Column("ip_hash", sa.Text),
    sa.Column("country", sa.CHAR(2)),
    sa.Column("user_agent", sa.Text),
    sa.PrimaryKeyConstraint("id", "ts"),
    postgresql_partition_by="RANGE (ts)",
)
daily_stats = sa.Table(
    "daily_stats",
    metadata,
    sa.Column("day", sa.Date, nullable=False),
    sa.Column("client_id", sa.Text, nullable=False),
    sa.Column("route", sa.Text, nullable=False),
    sa.Column("requests", sa.Integer, nullable=False),
    sa.Column("errors", sa.Integer, nullable=False),
    sa.Column("p95_ms", sa.Integer),
    sa.Column("unique_ips", sa.Integer),
    sa.PrimaryKeyConstraint("day", "client_id", "route"),
)
sa.Index("revisions_entity", revisions.c.entity, revisions.c.entity_id)
sa.Index(
    "verse_search_gin",
    verse_search.c.doc,
    postgresql_using="gin",
).ddl_if(dialect="postgresql")
sa.Index(
    "verses_iast_trgm",
    verses.c.iast,
    postgresql_using="gin",
    postgresql_ops={"iast": "gin_trgm_ops"},
).ddl_if(dialect="postgresql")
sa.Index(
    "translations_trgm",
    translations.c.body,
    postgresql_using="gin",
    postgresql_ops={"body": "gin_trgm_ops"},
).ddl_if(dialect="postgresql")
