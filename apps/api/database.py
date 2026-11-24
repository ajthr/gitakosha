from sqlalchemy import create_engine, event, make_url
from sqlalchemy.engine import Engine
from sqlalchemy.pool import StaticPool


def connect(url: str) -> Engine:
    database = make_url(url)
    if database.get_backend_name() == "sqlite":
        memory = database.database in {None, "", ":memory:"}
        engine = create_engine(
            url,
            poolclass=StaticPool if memory else None,
            connect_args={"check_same_thread": False},
            pool_pre_ping=True,
        )

        @event.listens_for(engine, "connect")
        def enable_foreign_keys(connection, _) -> None:
            connection.execute("PRAGMA foreign_keys = ON")

        return engine
    return create_engine(url, pool_pre_ping=True)
