# Bhagavad Gita

A 700-verse reference with a shared Python API, web reader, admin interface and native Android client.

Use Python 3.12, GNU Make and pnpm 10.12.1. Run `make setup` to install workspace dependencies and `make test` to check the repository layout. The native Android client lives in `apps/android` and uses Gradle with Kotlin DSL; see the [Android guide](docs/ANDROID.md).

The public API serves the 700-verse snapshot from PostgreSQL or SQLite. See the [API guide](docs/API.md) for local setup, client generation and deployment.

Browse the [documentation index](docs/README.md) for the architecture,
project decisions and contributor workflow.

Start the web reader, API and PostgreSQL with `docker compose -f docker-compose.dev.yml up --build --wait`. Open the reader at `http://localhost:5173`.

Code uses the MIT license. See data/LICENSE for content rights.

The [web reader guide](docs/WEB.md) provides the React development commands and GitHub Pages setup.

## Data import

Run `python scripts/import_legacy.py path/to/Bhagavad_Gita_Reference.html` to validate the embedded DATA object and write data/gita.json. The importer preserves all legacy keys, including pre for the unnumbered prelude and rn for the numbering note. It does not modify a database.

Run `python scripts/validate_data.py` to verify the snapshot. The validator compares compact IAST with transliterated Sanskrit. scripts/reading_variants.json records the 60 differing verses as offsets, expected transliterations and supplied readings. These include nasal spellings and sandhi differences. Review the source before changing an entry.

For speaker totals, count the nine Duryodhana quotations under Sanjaya and credit both speakers of the shared verse. This yields 701 credits across 700 verses. The prelude receives no separate credit.

To create the database, set DATABASE_URL from .env.example in your environment and run `alembic upgrade head`. For PostgreSQL use the postgresql+psycopg URL scheme.
