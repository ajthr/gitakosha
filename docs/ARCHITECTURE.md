# Bhagavad Gita Platform: architecture

## 1. Tech stack (chosen; alternatives noted only where it matters)
| Layer | Choice | Why |
|---|---|---|
| Database | PostgreSQL 16 (+`unaccent`, `pg_trgm`) | Relational content, full-text and fuzzy search, partitioned logs. SQLite would do for content alone, but not for concurrent admin edits plus logging. |
| API | Python 3.12, FastAPI, SQLAlchemy 2, Alembic, Pydantic v2 | First in your language list, OpenAPI generated from code, and your audit scripts are already Python. |
| Public web | Astro (static verse pages from the API at build time) + TypeScript | Each of the 700 verses gets an indexable URL. The current single-file app is not indexable. |
| Mobile | Capacitor wrapping the web build | One UI codebase. Go native only on a concrete limit (widgets, audio). |
| Admin | Vite + Preact + TS, served from `/admin`, same theme tokens | Small, no framework weight. `admin/index.html` is the starter. |
| Types | `openapi-typescript` generates the client for web, admin and mobile | One contract, no hand-written duplicates. |
| Hosting | Cloudflare in front (cache + WAF + rate limit) -> one container (Fly.io/Railway/VPS) + managed Postgres (Neon/Supabase) | Content GETs are cacheable, so the origin stays tiny. |
| Not included | Redis, queues, microservices | Not needed at this scale. Rate limiting starts at Cloudflare plus in-process limits. Add Redis only when measured. |

**Source of truth: the database.** A nightly job (and every publish) exports a JSON snapshot to `data/` and commits it. This gives you the open dataset, a backup, and input for CI validation. Never edit `data/` by hand.

## 2. Request / response contract
Every JSON response uses one envelope:
```json
{ "data": { }, "meta": { "requestId": "uuid", "apiVersion": "v1", "dataVersion": 42,
  "clientClass": "official|registered|anonymous", "pagination": { "nextCursor": null, "limit": 50 } },
  "error": null }
```
Errors: same envelope, `data: null`, `error: {code, message, details}`. Codes: `NOT_FOUND`, `INVALID_PARAM`, `RATE_LIMITED`, `UNAUTHORIZED`, `INTERNAL`. Headers: `X-Request-Id`, `ETag` (304 supported), `Cache-Control`, `RateLimit-Limit/Remaining/Reset`, `Deprecation`/`Sunset` when a version retires.
Pagination is cursor-based. `?fields=` trims payloads. `?include=` opts into heavy parts (words, commentaries).

## 3. Telling official clients from external ones
Be clear-eyed: **an API key shipped inside a web page or an app is not a secret.** Content is open, so the goal is analytics and abuse control, not secrecy. Three classes:

| Class | How identified | Limit (default) |
|---|---|---|
| official | `X-Client-Id: gita-web` / `gita-android` **+** allowed `Origin` (web) or Play Integrity token (Android) **+** `X-Client-Version` | 600/min |
| registered | `X-API-Key` (issued in admin; only a hash is stored) | 120/min, adjustable per client |
| anonymous | none | 30/min |

A spoofed official id without a matching origin or attestation falls to anonymous. Official clients are used for segmentation and tuning, never for trust. Anything that must be protected later (user data) uses real auth, not client identity.

## 4. Logging and analytics
- One middleware writes a row per request to `request_logs` (route template, status, latency, class, client, version, cache hit), batched asynchronously.
- Privacy: IPs are salted-hashed with a daily-rotating salt; no cookies, no user ids. Raw logs kept 90 days (monthly partitions dropped), `daily_stats` kept indefinitely.
- Admin shows: requests by class, top routes, error rate, p95 latency, top searches, top verses, client leaderboard. Alerts (email) on error-rate or latency spikes.
- Structured JSON app logs to stdout; Sentry (or similar) for exceptions.

## 5. Admin
Role-based (`owner/editor/viewer`), password + TOTP, session cookie (HttpOnly, SameSite). Editors change verses, translations, word analysis, commentary, glossary and themes. Every write stores before/after in `revisions`. Content moves `draft -> reviewed -> published`; **Publish** creates a `data_releases` row, rebuilds `verse_search`, exports the JSON snapshot and busts the CDN cache. Corrections are written to `corrections` automatically when published text changes.

## 6. Directory structure
```
gita-platform/
├─ apps/
│  ├─ api/            app/{main.py,routers/{public,admin}/,models/,schemas/,services/,middleware/{client_id,logging,ratelimit}.py}
│  │                  alembic/  tests/  pyproject.toml  Dockerfile
│  ├─ web/            Astro site (src/pages/[chapter]/[verse].astro, components, styles/theme.css)
│  ├─ admin/          Vite + Preact (starter: index.html)
│  └─ mobile/         Capacitor config + android/ (wraps apps/web)
├─ packages/
│  ├─ api-client/     generated TS client + types (from openapi.yaml)
│  └─ theme/          shared CSS tokens (light/dark, fonts)
├─ contracts/openapi.yaml
├─ db/                schema.sql  migrations/  seed/ (import of current JSON)
├─ data/              nightly JSON snapshot (generated, public, CC/open licence)
├─ scripts/           import_legacy.py  validate_data.py (translit + ID + refs)  export_snapshot.py
├─ infra/             docker-compose.yml  cloudflare/  fly.toml  backups/
├─ docs/              ARCHITECTURE.md  DATA_GUIDE.md  CONTRIBUTING.md  API.md
├─ .github/workflows/ ci.yml (lint, tests, validate_data, openapi diff)  deploy.yml
├─ LICENSE (code)   LICENSE-DATA (content)   README.md
```

## 7. Things you might have missed
1. **Data licensing per record**: `sources.license` and `attribution` exist; return attribution in `/v1/meta` and per-translation. Code licence (MIT/Apache) and data licence (CC-BY-SA or similar) must be separate files.
2. **Legacy import + validation**: `import_legacy.py` loads the current JSON; `validate_data.py` re-runs this audit (counts, ID sequence, Devanagari↔IAST, dangling refs) in CI and before every publish.
3. **Unicode**: store NFC; search folds diacritics (`unaccent`) and matches "krishna" to Kṛṣṇa; keep Devanagari and IAST search separate.
4. **API versioning policy**: `/v1` frozen except additive changes; breaking change means `/v2` and a `Sunset` date. CI runs an OpenAPI diff.
5. **Caching**: `ETag` + `Cache-Control: public, max-age` keyed on `dataVersion`; publish purges.
6. **Backups and restore drills**: daily `pg_dump` to object storage; test a restore quarterly.
7. **Security**: CORS allow-list for official origins, security headers, secrets in env/secret manager, dependency scanning, admin behind 2FA (optionally IP allow-list).
8. **Public error reports** (later): `POST /v1/reports` -> admin queue. It stays out of the read-only API for now.
9. **Future user features** (bookmarks, progress) belong in a separate `/me/*` module with real auth. Verse IDs are stable, so nothing here changes.
10. **i18n**: `translations.language` supports Malayalam/Hindi/etc. with no schema change.
11. **Legal**: terms of use, privacy page (India's DPDP Act applies once you hold user data), and a status page.
12. **Environments**: local (docker-compose), staging, production, each with seeded data.

## 8. Build order (keeps scope sane)
1. Schema + import + validation script -> 2. Read-only API + OpenAPI + client-class middleware -> 3. Web on the API (static verse pages) -> 4. Admin (editing + publish first, analytics second) -> 5. Capacitor Android -> 6. Content for chapters 2-18, in parallel from step 4 onward.
