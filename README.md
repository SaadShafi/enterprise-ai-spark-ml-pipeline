# Scalable ML Pipeline on Spark (Lakehouse)

[![Java CI](https://github.com/SaadShafi/enterprise-ai-spark-ml-pipeline/actions/workflows/java-ci.yml/badge.svg)](https://github.com/SaadShafi/enterprise-ai-spark-ml-pipeline/actions/workflows/java-ci.yml) [![Python CI](https://github.com/SaadShafi/enterprise-ai-spark-ml-pipeline/actions/workflows/python-ci.yml/badge.svg)](https://github.com/SaadShafi/enterprise-ai-spark-ml-pipeline/actions/workflows/python-ci.yml) [![CodeQL](https://github.com/SaadShafi/enterprise-ai-spark-ml-pipeline/actions/workflows/codeql.yml/badge.svg)](https://github.com/SaadShafi/enterprise-ai-spark-ml-pipeline/actions/workflows/codeql.yml) ![License](https://img.shields.io/badge/license-Apache--2.0-blue) ![Java](https://img.shields.io/badge/Java-21-orange) ![Python](https://img.shields.io/badge/Python-3.12-blue)

> **Project 4 of 16** in [**Enterprise AI Lab**](https://github.com/SaadShafi/enterprise-ai-lab): open-source, production-grade AI in Java + Python.
> Category: **Machine Learning** - Lead language: **Java**

Medallion lakehouse with Spark (Java) ML pipelines, data-quality gates and MLflow tracking.

## What's implemented

- **Medallion lakehouse pipeline** (`pipeline/`), with Parquet tables for each layer:
  - **Bronze**: append-only raw ingestion with batch metadata. Ingestion is idempotent: a batch that was already loaded is skipped using a manifest
  - **Silver**: cleaned and typed data. Data-quality expectations (not null, ranges, uniqueness, allowed values) decide what passes; failing rows go to a **quarantine** table with the reason
  - **Gold**: daily revenue and tip-rate aggregates by zone, plus an ML feature table
- **Data-quality report** for every run, with pass rate and per-rule failure counts
- **ML on gold features**: a tip-amount regression model, with every training run recorded in a run registry (parameters, metrics, data version)
- **Synthetic NYC-taxi-style raw data** with realistic dirt: nulls, negative fares, duplicates, impossible distances and bad timestamps
- **Java Apache Spark job** (`java-spark/`): the same bronze-to-silver-to-gold logic on Spark 4 (Dataset API), for data that doesn't fit on one machine
- **Java data-quality engine** (`domain/quality`): reusable expectations (NotNull, Range, Unique, AllowedValues) applied to records, in the spirit of Deequ / Great Expectations

## API

| Method | Path | Service | Purpose |
| --- | --- | --- | --- |
| POST | `/v1/pipeline/runs` | Python | Ingest a batch and run bronze to silver to gold plus model training |
| GET | `/v1/pipeline/runs` | Python | Run history with quality and model metrics |
| POST | `/api/v1/quality/validate` | Java | Validate records against data-quality expectations |


## Architecture

```mermaid
flowchart LR
    client["Client / upstream system"] -->|HTTPS + OAuth2 JWT| api
    subgraph java["Java 21 - Spring Boot (hexagonal)"]
        api["REST adapter<br/>/api/v1/pipeline-runs"] --> uc["Use case<br/>PipelineService"]
        uc --> policy["RiskPolicy<br/>(domain)"]
        uc --> audit["Audit adapter<br/>(masked)"]
        uc --> mlc["ML client adapter<br/>circuit breaker"]
    end
    subgraph py["Python 3.12 - FastAPI (clean architecture)"]
        ep["/v1/predict<br/>service token"] --> svc["PredictionService"] --> strat["ModelStrategy<br/>baseline, then trained model"]
    end
    mlc -->|REST, X-Service-Token| ep
```

| | Java (enterprise) | Python (AI) |
| --- | --- | --- |
| Role | Spark jobs in Java (Dataset API) and Spark MLlib pipelines<br/>Delta Lake / Iceberg tables and data-quality checks | PySpark equivalent notebook for comparison<br/>Analysis and charts |
| Framework | Spring Boot 3, Java 21 | FastAPI, Python 3.12 |
| Architecture | Hexagonal (ports and adapters), enforced by ArchUnit | Clean architecture |

**Target stack:** Apache Spark 3.5+, Delta Lake / Apache Iceberg, MinIO, Kafka, Airflow, Great Expectations / Deequ, MLflow, Trino

**Design patterns:** Medallion architecture (bronze/silver/gold), Pipeline, Builder (job config), Repository over tables

**System design:** Lakehouse with batch plus streaming ingestion, partitioning and Z-ordering, idempotent writes and schema evolution.

**Big data:** Required: flagship big data project (Hortonworks/Cloudera experience on a modern open stack).

## Quick start

```bash
git clone https://github.com/SaadShafi/enterprise-ai-spark-ml-pipeline.git && cd enterprise-ai-spark-ml-pipeline

# Python model service
cd python && uv sync && uv run pytest
ML_ENVIRONMENT=dev uv run uvicorn sparkml.main:app --reload   # http://localhost:8000/docs

# Java enterprise service (new terminal)
cd java && ./gradlew test bootRun                                  # http://localhost:8080

# Or the whole stack
cp .env.example .env && docker compose up --build
```

## Security

Security is a prerequisite here, not an afterthought:

- OAuth2/OIDC JWT with the `ai.analyze` scope, deny-by-default authorisation
- Validation at every boundary, request size limits, no internal errors leaked
- Service-to-service token (constant-time check); the service refuses to start without secrets outside dev
- Fail-safe circuit breaker: a model outage routes cases to manual review, never auto-approves
- Masked identifiers in the audit trail; non-root, minimal container images
- CodeQL, Dependabot, dependency review and pip-audit on every change

Project focus: Column-level masking; Table access control; Audit of data access.
See the [threat model](docs/security/threat-model.md) and [SECURITY.md](SECURITY.md).

## Tutorial

A step-by-step tutorial lives in [`docs/`](docs/index.md) (MkDocs Material):
[setup](docs/tutorial/01-setup.md) - [architecture](docs/tutorial/02-architecture.md) -
[Python service](docs/tutorial/03-python-model-service.md) - [Java service](docs/tutorial/04-java-service.md) -
[security](docs/tutorial/05-security.md) - [deploy and extend](docs/tutorial/06-deploy-and-extend.md)

```bash
pip install mkdocs-material && mkdocs serve   # http://localhost:8000
```

## Repository layout

```text
java/      Spring Boot service (domain, application, adapter, config)
python/    FastAPI model service (domain, application, adapters)
docs/      Tutorial, system design, ADRs, threat model, model card, roadmap
.github/   CI (Java, Python, CodeQL, docs, dependency review), Dependabot, templates
```

## Contributing

Contributions are welcome. See [CONTRIBUTING.md](CONTRIBUTING.md) and the [Code of Conduct](CODE_OF_CONDUCT.md).

## License

[Apache License 2.0](LICENSE). Built by [Muhammad Saad Shafi](https://saadshafi.com) as part of [Enterprise AI Lab](https://github.com/SaadShafi/enterprise-ai-lab).
