import os

from alembic import context
from baseline import metadata
from database import connect

engine = connect(os.environ["DATABASE_URL"])


def include_object(obj, name, kind, reflected, compare_to) -> bool:
    return not (
        engine.dialect.name == "sqlite"
        and kind == "index"
        and name in {"translations_trgm", "verse_search_gin", "verses_iast_trgm"}
    )


with engine.begin() as connection:
    context.configure(
        connection=connection,
        target_metadata=metadata,
        include_object=include_object,
        include_name=lambda name, kind, parents: (
            kind != "table"
            or (
                name is not None
                and name != "request_logs_default"
                and name != "verse_fts"
                and not name.startswith("verse_fts_")
            )
        ),
    )
    with context.begin_transaction():
        context.run_migrations()
engine.dispose()
