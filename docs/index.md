# Scalable ML Pipeline on Spark (Lakehouse)

**Project 4 of 16 in [Enterprise AI Lab](https://github.com/SaadShafi/enterprise-ai-lab)** - Machine Learning - lead language: **Java**

Medallion lakehouse with Spark (Java) ML pipelines, data-quality gates and MLflow tracking.

## What you will build

**Java**

- Spark jobs in Java (Dataset API) and Spark MLlib pipelines
- Delta Lake / Iceberg tables and data-quality checks

**Python**

- PySpark equivalent notebook for comparison
- Analysis and charts

## Architecture at a glance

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

Start with the [tutorial](tutorial/01-setup.md).
