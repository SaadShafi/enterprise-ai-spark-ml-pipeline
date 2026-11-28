"""Bronze / silver / gold tables stored as Parquet, with an idempotent ingestion manifest."""

from __future__ import annotations

import json
from dataclasses import asdict, dataclass, field
from datetime import UTC, datetime
from pathlib import Path

import pandas as pd
from sklearn.ensemble import HistGradientBoostingRegressor
from sklearn.metrics import mean_absolute_error
from sklearn.model_selection import train_test_split

from sparkml.pipeline.quality import QualityReport, validate


@dataclass
class RunRecord:
    batch_id: str
    status: str
    rows_bronze: int = 0
    rows_silver: int = 0
    rows_quarantined: int = 0
    dq_pass_rate: float = 1.0
    dq_failures: dict[str, int] = field(default_factory=dict)
    model_mae: float | None = None
    finished_at: str = ""


class Lakehouse:
    def __init__(self, root: Path) -> None:
        self.root = root
        for layer in ("bronze", "silver", "quarantine", "gold"):
            (root / layer).mkdir(parents=True, exist_ok=True)
        self.manifest = root / "_manifest.json"
        self.runs = root / "_runs.jsonl"

    # ---- manifest (idempotency) ---------------------------------------------------
    def _loaded_batches(self) -> set[str]:
        if not self.manifest.exists():
            return set()
        return set(json.loads(self.manifest.read_text()))

    def _mark_loaded(self, batch_id: str) -> None:
        batches = sorted(self._loaded_batches() | {batch_id})
        self.manifest.write_text(json.dumps(batches))

    # ---- layers ----------------------------------------------------------------------
    def ingest_bronze(self, raw: pd.DataFrame, batch_id: str, source: str) -> bool:
        if batch_id in self._loaded_batches():
            return False
        bronze = raw.astype(str).assign(
            _batch_id=batch_id, _source=source, _ingested_at=datetime.now(UTC).isoformat()
        )
        bronze.to_parquet(self.root / "bronze" / f"{batch_id}.parquet", index=False)
        self._mark_loaded(batch_id)
        return True

    def build_silver(self, batch_id: str) -> QualityReport:
        bronze = pd.read_parquet(self.root / "bronze" / f"{batch_id}.parquet")
        bronze = bronze.replace({"None": None, "nan": None})
        passed, quarantined, report = validate(bronze)
        silver = passed.assign(
            pickup_at=pd.to_datetime(passed["pickup_at"]),
            dropoff_at=pd.to_datetime(passed["dropoff_at"]),
            fare=passed["fare"].astype(float),
            tip=passed["tip"].astype(float),
            distance_km=passed["distance_km"].astype(float),
        )
        silver = silver[silver["dropoff_at"] > silver["pickup_at"]]
        silver.to_parquet(self.root / "silver" / f"{batch_id}.parquet", index=False)
        quarantined.to_parquet(self.root / "quarantine" / f"{batch_id}.parquet", index=False)
        return report

    def silver(self) -> pd.DataFrame:
        files = sorted((self.root / "silver").glob("*.parquet"))
        if not files:
            return pd.DataFrame()
        return pd.concat([pd.read_parquet(f) for f in files], ignore_index=True)

    def build_gold(self) -> pd.DataFrame:
        silver = self.silver()
        silver["day"] = silver["pickup_at"].dt.date.astype(str)
        gold = (
            silver.groupby(["day", "zone"])
            .agg(trips=("trip_id", "count"), revenue=("fare", "sum"), tips=("tip", "sum"))
            .reset_index()
        )
        gold["tip_rate"] = (gold["tips"] / gold["revenue"]).round(4)
        gold.to_parquet(self.root / "gold" / "daily_zone_revenue.parquet", index=False)
        features = silver.assign(
            hour=silver["pickup_at"].dt.hour,
            duration_min=(silver["dropoff_at"] - silver["pickup_at"]).dt.total_seconds() / 60,
            is_card=(silver["payment_type"] == "card").astype(int),
        )[["distance_km", "fare", "hour", "duration_min", "is_card", "tip"]]
        features.to_parquet(self.root / "gold" / "tip_features.parquet", index=False)
        return gold

    def train_tip_model(self) -> float:
        data = pd.read_parquet(self.root / "gold" / "tip_features.parquet")
        x = data.drop(columns=["tip"]).to_numpy()
        y = data["tip"].to_numpy()
        x_tr, x_te, y_tr, y_te = train_test_split(x, y, test_size=0.25, random_state=0)
        model = HistGradientBoostingRegressor(max_iter=100, random_state=0).fit(x_tr, y_tr)
        return float(mean_absolute_error(y_te, model.predict(x_te)))

    # ---- orchestration ----------------------------------------------------------------
    def run(self, raw: pd.DataFrame, batch_id: str, source: str = "synthetic") -> RunRecord:
        if not self.ingest_bronze(raw, batch_id, source):
            record = RunRecord(batch_id=batch_id, status="skipped_duplicate_batch")
        else:
            report = self.build_silver(batch_id)
            self.build_gold()
            record = RunRecord(
                batch_id=batch_id,
                status="succeeded",
                rows_bronze=report.rows_in,
                rows_silver=report.rows_passed,
                rows_quarantined=report.rows_in - report.rows_passed,
                dq_pass_rate=round(report.pass_rate, 4),
                dq_failures=report.failures_by_rule,
                model_mae=round(self.train_tip_model(), 4),
            )
        record.finished_at = datetime.now(UTC).isoformat()
        with self.runs.open("a") as fh:
            fh.write(json.dumps(asdict(record)) + "\n")
        return record

    def history(self) -> list[dict[str, object]]:
        if not self.runs.exists():
            return []
        return [json.loads(line) for line in self.runs.read_text().splitlines() if line]
