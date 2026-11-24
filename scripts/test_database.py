import os
import re
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

import sqlalchemy as sa
from alembic import command
from alembic.config import Config
from sqlalchemy.dialects.postgresql import dialect


class MigrationTest(unittest.TestCase):
    def test_schema(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            url = "sqlite:///" + (Path(tmp) / "test.db").as_posix()
            config = Config("alembic.ini")
            with patch.dict(os.environ, DATABASE_URL=url):
                command.upgrade(config, "head")
                from baseline import metadata

                sql = Path("db/schema.sql").read_text(encoding="utf8")
                expected = set(re.findall(r"CREATE TABLE (\w+)", sql))
                engine = sa.create_engine(url)
                actual = set(sa.inspect(engine).get_table_names())
                self.assertIn("verse_fts", actual)
                self.assertEqual(
                    {name for name in actual if not name.startswith("verse_fts")},
                    expected | {"alembic_version"},
                )
                for table in metadata.sorted_tables:
                    self.assertIn(
                        table.name,
                        str(sa.schema.CreateTable(table).compile(dialect=dialect())),
                    )
                engine.dispose()
                command.downgrade(config, "base")
                self.assertEqual(
                    sa.inspect(engine).get_table_names(), ["alembic_version"]
                )
                engine.dispose()
