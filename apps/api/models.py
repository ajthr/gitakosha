"""Application tables start from a copy of the immutable migration baseline."""

import sqlalchemy as sa
from baseline import metadata as initial

metadata = sa.MetaData()
for table in initial.sorted_tables:
    table.to_metadata(metadata)
