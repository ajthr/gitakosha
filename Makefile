.PHONY: setup test api-dev api-db api-test codegen codegen-typescript codegen-kotlin
OPENAPI_GENERATOR_JAR ?= .dev/api-tools/openapi-generator-cli-7.14.0.jar

setup:
	python -m pip install -r requirements-dev.txt
	pnpm install

test:
	python -m unittest discover -s scripts -v
	python scripts/validate_data.py

api-db:
	python -m alembic upgrade head
	python apps/api/seed.py

api-dev:
	python -m uvicorn main:create_app --factory --app-dir apps/api --port 8000 --reload

api-test:
	python -m unittest discover -s scripts -p "test_api.py" -v

codegen: codegen-typescript codegen-kotlin

codegen-typescript:
	npx --yes openapi-typescript@7.10.1 contracts/openapi.yaml -o packages/api-client/generated/schema.ts

codegen-kotlin:
	java -jar "$(OPENAPI_GENERATOR_JAR)" generate -i contracts/openapi.yaml -g kotlin --library jvm-retrofit2 --additional-properties packageName=org.gitakosha.api,serializationLibrary=kotlinx_serialization -o apps/android/build/generated/openapi
