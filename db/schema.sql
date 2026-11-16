-- Bhagavad Gita platform: PostgreSQL 16. Source of truth for all content.
CREATE EXTENSION IF NOT EXISTS unaccent;
CREATE EXTENSION IF NOT EXISTS pg_trgm;
CREATE TYPE review_status AS ENUM ('draft','reviewed','published');
CREATE TYPE translation_kind AS ENUM ('contemporary','literal','archive');
CREATE TYPE client_kind AS ENUM ('official','registered');
CREATE TYPE admin_role AS ENUM ('owner','editor','viewer');

CREATE TABLE sources (
  id text PRIMARY KEY,                 -- e.g. SRC-EDG-ARCHIVE
  title text NOT NULL, url text, license text, attribution text);

CREATE TABLE speakers (id text PRIMARY KEY, name_iast text NOT NULL, name_en text NOT NULL);

CREATE TABLE chapters (
  id smallint PRIMARY KEY CHECK (id BETWEEN 1 AND 18),
  name_sa text NOT NULL, name_iast text NOT NULL, name_en text NOT NULL,
  summary text, verse_count smallint NOT NULL);

CREATE TABLE verses (
  id text PRIMARY KEY CHECK (id ~ '^BG-\d{2}-\d{3}$'),       -- stable forever; never reused
  chapter_id smallint NOT NULL REFERENCES chapters,
  number smallint NOT NULL,                                  -- 700-verse numbering
  global_no smallint NOT NULL UNIQUE,                        -- 1..700
  sanskrit text NOT NULL, iast text NOT NULL,                -- stored NFC-normalized
  speaker_id text REFERENCES speakers, listener_id text REFERENCES speakers,
  alt_number_701 smallint,                                   -- chapter 13 only
  numbering_note text,
  prelude jsonb,                                             -- unnumbered verse: {sanskrit, iast, translation}
  status review_status NOT NULL DEFAULT 'draft',
  updated_at timestamptz NOT NULL DEFAULT now(),
  UNIQUE (chapter_id, number));

CREATE TABLE translations (
  id bigserial PRIMARY KEY,
  verse_id text NOT NULL REFERENCES verses ON DELETE CASCADE,
  language char(2) NOT NULL DEFAULT 'en',                    -- ISO 639-1: en, ml, hi...
  kind translation_kind NOT NULL,
  source_id text REFERENCES sources, body text NOT NULL,
  UNIQUE (verse_id, language, kind, source_id));

CREATE TABLE word_analysis (
  verse_id text NOT NULL REFERENCES verses ON DELETE CASCADE,
  position smallint NOT NULL,
  sanskrit text NOT NULL, iast text NOT NULL, root text, grammar text, pos text,
  literal text, contextual text,
  PRIMARY KEY (verse_id, position));

CREATE TABLE explanations (
  verse_id text PRIMARY KEY REFERENCES verses ON DELETE CASCADE,
  summary text, detail text, practical text,
  concepts text[] DEFAULT '{}', misunderstandings text[] DEFAULT '{}', reflections text[] DEFAULT '{}');

CREATE TABLE commentaries (
  id bigserial PRIMARY KEY,
  verse_id text NOT NULL REFERENCES verses ON DELETE CASCADE,
  tradition text NOT NULL, commentator text NOT NULL, summary text NOT NULL,
  source_id text REFERENCES sources);

CREATE TABLE cross_references (
  from_verse text NOT NULL REFERENCES verses ON DELETE CASCADE,
  to_verse text NOT NULL REFERENCES verses ON DELETE CASCADE,
  relationship text NOT NULL, note text,
  PRIMARY KEY (from_verse, to_verse, relationship));

CREATE TABLE glossary_terms (
  id text PRIMARY KEY, sanskrit text NOT NULL, iast text NOT NULL, meaning text NOT NULL);
CREATE TABLE glossary_verses (
  term_id text REFERENCES glossary_terms ON DELETE CASCADE,
  verse_id text REFERENCES verses ON DELETE CASCADE, sort smallint NOT NULL DEFAULT 0,
  PRIMARY KEY (term_id, verse_id));

CREATE TABLE themes (id text PRIMARY KEY, title text NOT NULL, description text);
CREATE TABLE theme_chapters (theme_id text REFERENCES themes ON DELETE CASCADE, chapter_id smallint REFERENCES chapters, PRIMARY KEY (theme_id, chapter_id));
CREATE TABLE theme_verses  (theme_id text REFERENCES themes ON DELETE CASCADE, verse_id text REFERENCES verses, sort smallint DEFAULT 0, PRIMARY KEY (theme_id, verse_id));
CREATE TABLE popular_verses (verse_id text PRIMARY KEY REFERENCES verses, label text NOT NULL, sort smallint DEFAULT 0);

-- Search: rebuilt by the publish job (unaccent is not IMMUTABLE, so no generated column)
CREATE TABLE verse_search (verse_id text PRIMARY KEY REFERENCES verses ON DELETE CASCADE, doc tsvector NOT NULL);
CREATE INDEX verse_search_gin ON verse_search USING gin (doc);
CREATE INDEX verses_iast_trgm ON verses USING gin (iast gin_trgm_ops);
CREATE INDEX translations_trgm ON translations USING gin (body gin_trgm_ops);

-- Content governance
CREATE TABLE data_releases (version integer PRIMARY KEY, published_at timestamptz NOT NULL DEFAULT now(), notes text, schema_version smallint NOT NULL DEFAULT 1);
CREATE TABLE corrections (                                   -- public corrections log
  id bigserial PRIMARY KEY, verse_id text NOT NULL REFERENCES verses, field text NOT NULL,
  was text, now text, reason text, release_version integer REFERENCES data_releases, created_at timestamptz DEFAULT now());
CREATE TABLE revisions (                                     -- every admin edit
  id bigserial PRIMARY KEY, entity text NOT NULL, entity_id text NOT NULL,
  admin_id bigint, before jsonb, after jsonb, created_at timestamptz DEFAULT now());
CREATE INDEX revisions_entity ON revisions (entity, entity_id);

-- Access control
CREATE TABLE admin_users (
  id bigserial PRIMARY KEY, email text UNIQUE NOT NULL, password_hash text NOT NULL,
  role admin_role NOT NULL DEFAULT 'editor', totp_secret text, active boolean DEFAULT true, created_at timestamptz DEFAULT now());
CREATE TABLE api_clients (
  id text PRIMARY KEY,                                       -- 'gita-web', 'gita-android', or slug of external client
  name text NOT NULL, kind client_kind NOT NULL, contact_email text,
  key_prefix text, key_hash text,                            -- store only a hash; show full key once
  allowed_origins text[] DEFAULT '{}', rate_limit_per_min integer NOT NULL DEFAULT 120,
  active boolean DEFAULT true, created_at timestamptz DEFAULT now(), last_seen_at timestamptz);

-- Logging and analytics (no PII: IPs are salted+hashed, rotated daily)
CREATE TABLE request_logs (
  id bigserial, ts timestamptz NOT NULL DEFAULT now(),
  request_id uuid NOT NULL, client_id text, client_class text NOT NULL,   -- official|registered|anonymous
  client_version text, method text NOT NULL, route text NOT NULL,         -- route template, not raw path
  status smallint NOT NULL, latency_ms integer NOT NULL, cache_hit boolean,
  ip_hash text, country char(2), user_agent text,
  PRIMARY KEY (id, ts)) PARTITION BY RANGE (ts);                           -- monthly partitions, 90-day retention
CREATE TABLE daily_stats (
  day date NOT NULL, client_id text NOT NULL, route text NOT NULL,
  requests integer NOT NULL, errors integer NOT NULL, p95_ms integer, unique_ips integer,
  PRIMARY KEY (day, client_id, route));
