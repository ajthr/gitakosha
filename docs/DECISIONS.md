# Platform decisions

These decisions supersede the original ARCHITECTURE.md proposal.

* Maintain contracts/openapi.yaml first. Generate TypeScript and Kotlin clients during builds to keep all clients aligned. Version 1 changes are additive.
* Use React, Vite and TypeScript for both browser applications to share tooling. Prerender public verse routes for indexing. Load public/config.json at runtime for independent deployment.
* Use native Kotlin, Compose and Material 3 on Android. BuildConfig points at a stable API domain. Drop Capacitor and desktop to keep the scope to three clients.
* Keep PostgreSQL 16 as primary. Support SQLite for smaller installations using JSON arrays, ordinary log tables and FTS5 for search. PostgreSQL remains the target for concurrent writes.
* Use environment configuration and bearer access and refresh tokens with TOTP for administration. Client IDs only inform analytics and rate limiting.
* Keep 700 stable IDs. Chapter 13 has 34 numbered verses. Preserve the question as an unnumbered prelude with a note on BG-13-001.
* Use MIT for code. Preserve source-specific terms for content pending verification of redistribution rights.
