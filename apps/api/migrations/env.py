import os

from alembic import context
from baseline import metadata
from sqlalchemy import create_engine

engine = create_engine(os.environ["DATABASE_URL"])
with engine.begin() as connection:
    context.configure(
        connection=connection,
        target_metadata=metadata,
        include_name=lambda name, kind, parents: (
            kind != "table" or name != "request_logs_default"
        ),
    )
    with context.begin_transaction():
        context.run_migrations()
engine.dispose()
