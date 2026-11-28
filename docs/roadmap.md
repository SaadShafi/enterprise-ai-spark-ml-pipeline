# Next steps: Scalable ML Pipeline on Spark (Lakehouse)

The core of this project is implemented and tested (see [Features and API](features.md)).
These are the production upgrades planned next:

- [ ] Train on the full public dataset (NYC Taxi trips, Amazon reviews (large public sets)) and publish metrics in the model card
- [ ] Target architecture at scale: Lakehouse with batch plus streaming ingestion, partitioning and Z-ordering, idempotent writes and schema evolution.
- [ ] Observability: OpenTelemetry traces, Grafana dashboards, load-test results
- [ ] Hardening: rate limiting, signed model artifacts, SBOM and signed releases
- [ ] Demo video and a hosted live demo

## Target stack

- Apache Spark 3.5+
- Delta Lake / Apache Iceberg
- MinIO
- Kafka
- Airflow
- Great Expectations / Deequ
- MLflow
- Trino
