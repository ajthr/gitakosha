from alembic import op
from baseline import metadata

revision = "0001"
down_revision = None


def upgrade() -> None:
    bind = op.get_bind()
    if bind.dialect.name == "postgresql":
        op.execute("CREATE EXTENSION IF NOT EXISTS unaccent")
        op.execute("CREATE EXTENSION IF NOT EXISTS pg_trgm")
    metadata.create_all(bind)
    if bind.dialect.name == "postgresql":
        op.execute(
            "CREATE TABLE request_logs_default PARTITION OF request_logs DEFAULT"
        )


def downgrade() -> None:
    metadata.drop_all(op.get_bind())
