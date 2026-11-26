FROM python:3.12-slim AS base
WORKDIR /srv/gitakosha
ENV PYTHONUNBUFFERED=1 PYTHONDONTWRITEBYTECODE=1
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY apps/api apps/api
COPY contracts/openapi.yaml contracts/
COPY alembic.ini .
COPY data/gita.json data/
RUN useradd --create-home gitakosha && chown -R gitakosha:gitakosha /srv/gitakosha

FROM base AS test
COPY requirements-dev.txt .
RUN pip install --no-cache-dir -r requirements-dev.txt
COPY scripts scripts/
USER gitakosha

FROM base AS runtime
USER gitakosha
EXPOSE 8000
CMD ["uvicorn", "main:create_app", "--factory", "--app-dir", "apps/api", "--host", "0.0.0.0", "--port", "8000"]
