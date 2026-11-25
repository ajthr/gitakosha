FROM python:3.12-slim
WORKDIR /srv/gitakosha
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY apps/api apps/api
COPY alembic.ini .
COPY data/gita.json data/
RUN useradd --create-home gitakosha && chown -R gitakosha:gitakosha /srv/gitakosha
USER gitakosha
EXPOSE 8000
CMD ["uvicorn", "main:create_app", "--factory", "--app-dir", "apps/api", "--host", "0.0.0.0", "--port", "8000"]
