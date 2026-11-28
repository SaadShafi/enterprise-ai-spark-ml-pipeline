# Features and API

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
