# Gitakosha web reader

Use Node.js 20.19 or newer and pnpm 10.12.1. From the repository root:

```sh
pnpm install --frozen-lockfile
docker compose -f docker-compose.dev.yml up --build --wait
pnpm --filter web dev
```

The reader opens at `http://localhost:5173` and loads the API address from `apps/web/public/config.json`. The default targets the development API on port 8000. If you use another address, edit the public configuration file locally and allow the reader origin in the API's `CORS_ORIGINS`. The runtime JSON should only contain public values.

```sh
pnpm --filter web test
pnpm --filter web build
pnpm --filter web preview
make test
```

The build checks the OpenAPI types, prerenders the 700 numbered verses from the validated snapshot, and generates a sitemap and a GitHub Pages fallback. The live app loads verse text, translations and reference data from the API. Browser preferences store only the reader text size and theme.

Design tokens come from the Gitakosha Penpot foundations. After editing `design/tokens.json`, regenerate the shared CSS and Compose theme with `python scripts/generate_theme.py`. Use `--check` to check for drift.

## GitHub Pages

Choose **GitHub Actions** as the Pages source. Set the GitHub Actions repository variable `WEB_API_BASE_URL` to the published HTTPS API address without a trailing `/v1`. Add the Pages origin to the API's `CORS_ORIGINS` and leave any repository subpath out of that origin. For example, a reader hosted under `https://ajthr.github.io/gitakosha/` uses `https://ajthr.github.io` as its browser origin.

The Pages workflow reads the site's origin and subpath and writes the API address to the published `config.json`. The browser fetches that file at runtime. The workflow runs on relevant pushes to `main` and can also be triggered manually. [GitHub Pages build configuration](https://vite.dev/guide/static-deploy#github-pages).
