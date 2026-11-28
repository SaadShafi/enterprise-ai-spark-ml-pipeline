# System design

## C4 level 1: context

```mermaid
flowchart TB
    user["Analyst / upstream system"] -->|uses| sys["Scalable ML Pipeline on Spark (Lakehouse)"]
    sys -->|validates tokens with| idp["Identity provider (Keycloak / OIDC)"]
    sys -->|emits metrics and traces to| obs["Observability (Prometheus, Grafana, OpenTelemetry)"]
```

## C4 level 2: containers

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

## Target design

Lakehouse with batch plus streaming ingestion, partitioning and Z-ordering, idempotent writes and schema evolution.

## Technology choices

- Apache Spark 3.5+
- Delta Lake / Apache Iceberg
- MinIO
- Kafka
- Airflow
- Great Expectations / Deequ
- MLflow
- Trino

## Big data

Required: flagship big data project (Hortonworks/Cloudera experience on a modern open stack).

## Quality attributes

| Attribute | Approach |
| --- | --- |
| Security | OAuth2 JWT, deny by default, validation at every boundary, fail-safe defaults |
| Reliability | Circuit breaker and timeouts between services; health probes |
| Observability | Actuator and Prometheus metrics, structured logs, OpenTelemetry traces (roadmap) |
| Maintainability | Hexagonal / clean architecture, enforced by ArchUnit; ADRs for decisions |
| Evolvability | Ports and adapters: models, stores and providers swap without touching the core |
