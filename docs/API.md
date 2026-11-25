# Gitakosha public API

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

`make api-db` applies Alembic migrations and imports release 1 in a single seed transaction. Re-running it preserves a database that already has a release. For PostgreSQL, use a `postgresql+psycopg://` URL and enable the `unaccent` and `pg_trgm` extensions through the migration role.

Set `CORS_ORIGINS` to a comma-separated list of browser origins. Official browser analytics use an allowed origin, the client ID and the client version. Android requests identify themselves with `X-Client-Id: gita-android` and remain in the anonymous rate tier until attestation is integrated. Configure `LOG_IP_SECRET` in the host secret store for stable daily log pseudonyms across process restarts. Limits apply per process and reset every minute. Provision any shared ingress limit and log retention through the host.

Read endpoints return `data`, `meta` and `error`. List cursors are opaque to clients and should be reused with the original filters. Clients can send `If-None-Match` on GET and keep the saved response body after a `304`. Use the `Retry-After` header after a `429`. A dotted Chapter 13 search can return both numbering schemes. The canonical result comes first, and verse URLs keep canonical IDs and numbering.

## Tests and client generation

Run `make test` for data validation and the public API suite on SQLite. To run the same API suite against PostgreSQL, set `TEST_POSTGRES_URL` to a PostgreSQL 16 server with a test role that can create and drop databases, then run `make api-test`. The suite creates its own temporary database.

Run `make codegen` with Node.js, Java 17 or newer, and the [OpenAPI Generator 7.14.0 JAR](https://repo.maven.apache.org/maven2/org/openapitools/openapi-generator-cli/7.14.0/). Set the Make variable `OPENAPI_GENERATOR_JAR` to the downloaded file. TypeScript output goes to `packages/api-client/generated/` and Kotlin output goes to `apps/android/build/generated/openapi/`.

## Deployment

Build the Docker image from the repository root with `docker build -f apps/api/Dockerfile -t gitakosha-api .`. The container listens on port 8000. On the target database, run `python -m alembic upgrade head` followed by `python apps/api/seed.py` before routing traffic. Check `/healthz` and confirm `/v1/meta` reports 700 verses and the expected data version. Set the stable API hostname through the hosting provider.

### Railway

Set `RAILWAY_DOCKERFILE_PATH=apps/api/Dockerfile` and `PORT=8000`. Attach PostgreSQL and set `DATABASE_URL` with the psycopg dialect. Configure the migration and seed commands as a single pre-deploy step and use `/healthz` for the health check. [Dockerfile configuration](https://docs.railway.com/builds/dockerfiles), [pre-deploy commands](https://docs.railway.com/deployments/pre-deploy-command).

### PythonAnywhere

Use a matching Python 3.12 virtual environment and install `requirements.txt`. Configure the environment for both the migration console and the web worker. For a manually configured WSGI app, add the absolute `apps/api` directory to `sys.path` and import `application` from `wsgi`. Use an absolute SQLite URL if deploying with SQLite. Run the migration and seed in the console, then reload the web app. [Manual WSGI configuration](https://help.pythonanywhere.com/pages/WebAppBasics/), [environment configuration](https://help.pythonanywhere.com/pages/EnvironmentVariables).

### AWS

Push the image to the target registry and run it as an ECS Fargate service behind a load balancer. Map port 8000 and use PostgreSQL 16 on RDS. Inject the connection URL and log secret through the task definition. Run the migration and seed as a one-off task using the same image and database network access before updating the service. Configure the target group to check `/healthz`. [Fargate task definitions](https://docs.aws.amazon.com/AmazonECS/latest/developerguide/task_definition_parameters.html), [one-off ECS tasks](https://docs.aws.amazon.com/AmazonECS/latest/APIReference/API_RunTask.html).
