# Gitakosha web reader

Start the reader, API and PostgreSQL from the repository root.

```sh
docker compose -f docker-compose.dev.yml up --build --wait
```

Open `http://localhost:5173`. Vite reloads changes to the reader source. Run `up --build` again after changing public assets or frontend dependencies.

Set `WEB_PORT` to change the reader port or `API_PORT` to change the directly published API port. The browser requests `/v1/` on the reader's own origin, and Vite forwards it to the API on the Compose network.

To run Vite on the host, use Node.js 20.19 or newer and pnpm 10.12.1.

```sh
pnpm install --frozen-lockfile
docker compose -f docker-compose.dev.yml up --build --wait api
pnpm --filter web dev
```

Vite on the host forwards `/v1/` to `http://127.0.0.1:8000`. Set `WEB_API_PROXY_TARGET` if you changed the API port or want Vite to use a different API.

```sh
pnpm --filter web test
pnpm --filter web build
pnpm --filter web preview
make test
```

The build checks the OpenAPI types, prerenders the 700 numbered verses from the validated snapshot, and generates a sitemap and a GitHub Pages fallback. The live app loads verse text, translations and reference data from the API. Browser preferences store only the reader text size and theme.

Design tokens come from the Gitakosha Penpot foundations. After editing `design/tokens.json`, regenerate the shared CSS and Compose theme with `python scripts/generate_theme.py`. Use `--check` to check for drift.

## Support page

The reader links to `/support/`. Set `VITE_SUPPORT_COFFEE_URL`, `VITE_SUPPORT_DONATE_URL` and `VITE_SUPPORT_SPONSOR_URL` to the public HTTPS checkout or sponsorship pages. Each giving link becomes available independently. Use `.env` with Docker Compose, environment variables for local Vite builds, or repository variables of the same names for GitHub Pages. Rebuild the site to publish changes to the links.

## GitHub Pages

Choose **GitHub Actions** as the Pages source. Set the GitHub Actions repository variable `WEB_API_BASE_URL` to the published HTTPS API address without a trailing `/v1`. Add the Pages origin to the API's `CORS_ORIGINS` and leave any repository subpath out of that origin. For example, a reader hosted under `https://ajthr.github.io/gitakosha/` uses `https://ajthr.github.io` as its browser origin.

The Pages workflow reads the site's origin and subpath and writes the API address to the published `config.json`. The browser fetches that file at runtime. The workflow runs on relevant pushes to `main` and can also be triggered manually. [GitHub Pages build configuration](https://vite.dev/guide/static-deploy#github-pages).
