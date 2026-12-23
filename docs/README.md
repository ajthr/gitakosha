# Gitakosha documentation

This directory contains the project documentation.

## Guides

- [API guide](API.md) — run, test, generate clients and deploy the FastAPI service.
- [Android guide](ANDROID.md) — build, configure and test the native Kotlin client.
- [Architecture](ARCHITECTURE.md) — platform structure, request handling and data flow.
- [Decisions](DECISIONS.md) — decisions that define the clients, storage and API contract.

The API contract is maintained in [contracts/openapi.yaml](../contracts/openapi.yaml).
When the API is running, its interactive Scalar reference is available at
/docs, and the contract JSON is available at /openapi.json.
