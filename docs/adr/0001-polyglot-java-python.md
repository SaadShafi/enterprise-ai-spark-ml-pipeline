# ADR 0001: Java for the enterprise service, Python for models

**Status:** Accepted

## Context

Scalable ML Pipeline on Spark (Lakehouse) needs both state-of-the-art ML tooling and enterprise-grade integration,
security and operability.

## Decision

Python owns training, evaluation and inference (PySpark equivalent notebook for comparison, Analysis and charts).
Java owns the public API, security, workflows and integration (Spark jobs in Java (Dataset API) and Spark MLlib pipelines, Delta Lake / Iceberg tables and data-quality checks).
They communicate over a versioned HTTP contract (`POST /v1/predict`) and, where
streaming is needed, Kafka events with a schema registry. Lead language for this project:
**Java**.

## Consequences

- Each side uses its strongest ecosystem; no logic is written twice.
- The contract must be versioned and tested on both sides.
- Two build toolchains in CI (Gradle and uv).
