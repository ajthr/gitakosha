# Gitakosha public API

## Local development with Docker

From the repository root, start the API and PostgreSQL 16 with Docker Compose.

```sh
docker compose -f docker-compose.dev.yml up --build --wait api
```

The API waits for PostgreSQL, applies migrations and seeds the 700-verse snapshot before it starts. Uvicorn reloads changes under `apps/api`. The API is available at `http://127.0.0.1:8000`. Set `API_PORT` to use a different host port. PostgreSQL has no host port and retains its data in a named volume.

```sh
docker compose -f docker-compose.dev.yml logs -f api
docker compose -f docker-compose.dev.yml exec db psql -U gitakosha -d gitakosha
docker compose -f docker-compose.dev.yml down
```

To apply new migration files during development, restart the API with `docker compose -f docker-compose.dev.yml restart api`. Use `up --build` after changing Python dependencies.

## Local development with Python

Use Python 3.12. Install the development requirements from the repository root.

```sh
python -m pip install -r requirements-dev.txt
```

Set the runtime environment before starting the API. The server reads environment variables directly. For a local SQLite database in PowerShell, run the following from the repository root.

```powershell
$env:DATABASE_URL = 'sqlite:///gita.sqlite3'
$env:CORS_ORIGINS = 'http://localhost:5173'
make api-db
make api-dev
Invoke-RestMethod http://127.0.0.1:8000/healthz
Invoke-RestMethod http://127.0.0.1:8000/v1/verses/13.1
```

`make api-db` applies Alembic migrations, then imports release 1 in a single seed transaction. Re-running it preserves a database that already has a release. For PostgreSQL, use a `postgresql+psycopg://` URL and enable the `unaccent` and `pg_trgm` extensions through the migration role.

Set `CORS_ORIGINS` to a comma-separated list of browser origins. Official browser analytics use an allowed origin, the client ID and the client version. Android requests identify themselves with `X-Client-Id: gita-android` and remain in the anonymous rate tier until attestation is integrated. Configure `LOG_IP_SECRET` in the host secret store for stable daily log pseudonyms across process restarts. Limits apply per process and reset every minute. Provision any shared ingress limit and log retention through the host.

Read endpoints return `data`, `meta` and `error`. List cursors are opaque to clients and should be reused with the original filters. Clients can send `If-None-Match` on GET and keep the saved response body after a `304`. Use the `Retry-After` header after a `429`. A dotted Chapter 13 search can return both numbering schemes. The canonical result comes first, and verse URLs keep canonical IDs and numbering.

## Tests and client generation

Run `make test` for data validation and the public API suite on SQLite. To run the same API suite against PostgreSQL, set `TEST_POSTGRES_URL` to a PostgreSQL 16 server with a test role that can create and drop databases, then run `make api-test`. The suite creates its own temporary database.

For a Docker-only run, use the test Compose file. It runs the public API suite on both SQLite and PostgreSQL 16, checks CORS preflights against a fixed reader origin, and validates the dataset. The PostgreSQL service uses temporary storage and publishes no ports.

```sh
docker compose -f docker-compose.test.yml up --build --exit-code-from tests
docker compose -f docker-compose.test.yml down
```

Run `make codegen` with Node.js, Java 17 or newer, and the [OpenAPI Generator 7.14.0 JAR](https://repo.maven.apache.org/maven2/org/openapitools/openapi-generator-cli/7.14.0/). Set the Make variable `OPENAPI_GENERATOR_JAR` to the downloaded file. TypeScript output goes to `packages/api-client/generated/` and Kotlin output goes to `apps/android/build/generated/openapi/`.

## Deployment

Build the Docker image from the repository root with `docker build -f apps/api/Dockerfile -t gitakosha-api .`. The container listens on port 8000. On the target database, run `python -m alembic upgrade head` followed by `python apps/api/seed.py` before routing traffic. Check `/healthz` and confirm `/v1/meta` reports 700 verses and the expected data version. Set the stable API hostname through the hosting provider.

### Docker Compose with an external database

Copy `.env.example` to `.env`, or provide the equivalent shell environment. Set `DATABASE_URL` to the external PostgreSQL connection URL, using `postgresql+psycopg://` and the provider's TLS settings. Supply a private `LOG_IP_SECRET` and keep the database credentials outside Git.

```sh
docker compose build
docker compose run --rm --no-deps api /bin/sh -ec "python -m alembic upgrade head && python apps/api/seed.py"
docker compose up -d --wait
```

The database must be reachable from the container. For a separate migration role, run the one-off command with its connection URL and give the long-running service its runtime connection URL. The default listener is `127.0.0.1:8000`. Set `API_BIND_ADDRESS` and `API_PORT` for your host, and terminate public HTTPS at the hosting provider or an existing reverse proxy.

The `web` service serves the built reader at `http://localhost:5173` by default. Set `WEB_BIND_ADDRESS` and `WEB_PORT` for the host listener. When deploying publicly, set `WEB_API_BASE_URL` to the API's public HTTPS base URL and `WEB_SITE_ORIGIN` to the reader's exact public HTTPS origin, including any nondefault port. Compose uses `WEB_SITE_ORIGIN` for canonical links and the API's default CORS allowlist. If you set `CORS_ORIGINS` explicitly, include the reader origin and any other authorized browser origins, separated by commas.

### Render with Neon

Link the Render web service to the GitHub repository and choose `main`. Disable Render Auto-Deploy because the [GitHub deployment workflow](../.github/workflows/deploy-api.yml) triggers deployments after validation. Leave Render's Root Directory blank so the build can access the root requirements, OpenAPI contract and snapshot.

| Setting | Docker runtime | Python runtime |
| --- | --- | --- |
| Dockerfile Path | `apps/api/Dockerfile` | |
| Build Command | Dockerfile default | `pip install -r requirements.txt` |
| Start Command | Dockerfile default | `uvicorn main:create_app --factory --app-dir apps/api --host 0.0.0.0 --port $PORT` |
| Runtime environment | `PORT=8000` | `PYTHON_VERSION=3.12.12` |

Set the health check path to `/healthz`. In Render's Environment settings, set `DATABASE_URL` to the Neon runtime role's pooled connection URL. Use the `postgresql+psycopg://` dialect and preserve Neon's TLS parameters. Set `CORS_ORIGINS` to the deployed browser origins and `LOG_IP_SECRET` to a private random value. [Render FastAPI setup](https://render.com/docs/deploy-fastapi), [Render Docker setup](https://render.com/docs/docker), [Neon connection pooling](https://neon.com/docs/connect/connection-pooling).

Add these settings under **Settings → Environments → production** on GitHub. Use repository Actions secrets and variables if environment configuration is unavailable on your plan.

| Name | Kind | Value |
| --- | --- | --- |
| `MIGRATION_DATABASE_URL` | Required secret | The direct TLS connection URL for the PostgreSQL migration role, using the psycopg dialect. |
| `RENDER_DEPLOY_HOOK_URL` | Required secret | The HTTPS Deploy Hook URL from the Render service settings. |
| `RENDER_API_KEY` | Optional secret | A Render API key with read access to deployments. Pair it with `RENDER_SERVICE_ID`. |
| `RENDER_SERVICE_ID` | Optional variable | The Render `srv-…` ID. Pair it with `RENDER_API_KEY`. |
| `API_BASE_URL` | Optional variable | Public HTTPS service URL, for smoke tests after the Render API confirms the deployment is live. |

Push or merge to `main`, or run **Deploy API** manually from `main` after the workflow is on the default branch. It reuses the API checks, migrates and seeds PostgreSQL, then requests a deploy for the exact tested commit. Render Free requires the migration to run outside the service's pre-deploy command. With the two optional Render settings, the workflow waits for that commit to go live. Add `API_BASE_URL` to check health and the 700-verse count automatically. With only the deploy hook, check rollout in the Render dashboard after the workflow reports acceptance. [Render deployment and pre-deploy behavior](https://render.com/docs/deploys), [deploy hook responses](https://render.com/docs/deploy-hooks).

### Railway

Set `RAILWAY_DOCKERFILE_PATH=apps/api/Dockerfile` and `PORT=8000`. Attach PostgreSQL and set `DATABASE_URL` with the psycopg dialect. Configure the migration and seed commands as a single pre-deploy step and use `/healthz` for the health check. [Dockerfile configuration](https://docs.railway.com/builds/dockerfiles), [pre-deploy commands](https://docs.railway.com/deployments/pre-deploy-command).

### PythonAnywhere

Use a matching Python 3.12 virtual environment and install `requirements.txt`. Configure the environment for both the migration console and the web worker. For a manually configured WSGI app, add the absolute `apps/api` directory to `sys.path` and import `application` from `wsgi`. Use an absolute SQLite URL if deploying with SQLite. Run the migration and seed in the console, then reload the web app. [Manual WSGI configuration](https://help.pythonanywhere.com/pages/WebAppBasics/), [environment configuration](https://help.pythonanywhere.com/pages/EnvironmentVariables).

### AWS

Push the image to the target registry and run it as an ECS Fargate service behind a load balancer. Map port 8000 and use PostgreSQL 16 on RDS. Inject the connection URL and log secret through the task definition. Run the migration and seed as a one-off task using the same image and database network access before updating the service. Configure the target group to check `/healthz`. [Fargate task definitions](https://docs.aws.amazon.com/AmazonECS/latest/developerguide/task_definition_parameters.html), [one-off ECS tasks](https://docs.aws.amazon.com/AmazonECS/latest/APIReference/API_RunTask.html).
