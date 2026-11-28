"""Data-quality expectations (in the spirit of Great Expectations / Deequ)."""

from __future__ import annotations

from collections.abc import Sequence
from dataclasses import dataclass

import pandas as pd


@dataclass(frozen=True)
class Expectation:
    name: str
    column: str
    kind: str  # not_null | between | in_set | unique | parseable_datetime
    low: float | None = None
    high: float | None = None
    allowed: tuple[str, ...] = ()

    def failures(self, df: pd.DataFrame) -> pd.Series:
        col = df[self.column]
        if self.kind == "not_null":
            return col.isna()
        if self.kind == "between":
            values = pd.to_numeric(col, errors="coerce")
            return values.isna() | (values < self.low) | (values > self.high)
        if self.kind == "in_set":
            return ~col.isin(self.allowed)
        if self.kind == "unique":
            return col.duplicated(keep="first")
        if self.kind == "parseable_datetime":
            return pd.to_datetime(col, errors="coerce").isna()
        raise ValueError(f"unknown expectation kind: {self.kind}")


TRIP_EXPECTATIONS: tuple[Expectation, ...] = (
    Expectation("trip_id_unique", "trip_id", "unique"),
    Expectation("zone_not_null", "zone", "not_null"),
    Expectation("pickup_parseable", "pickup_at", "parseable_datetime"),
    Expectation("dropoff_parseable", "dropoff_at", "parseable_datetime"),
    Expectation("fare_range", "fare", "between", 0.0, 1_000.0),
    Expectation("tip_range", "tip", "between", 0.0, 500.0),
    Expectation("distance_range", "distance_km", "between", 0.0, 200.0),
    Expectation("payment_type_known", "payment_type", "in_set", allowed=("card", "cash")),
)


@dataclass
class QualityReport:
    rows_in: int
    rows_passed: int
    failures_by_rule: dict[str, int]

    @property
    def pass_rate(self) -> float:
        return self.rows_passed / self.rows_in if self.rows_in else 1.0


def validate(
    df: pd.DataFrame, expectations: Sequence[Expectation] = TRIP_EXPECTATIONS
) -> tuple[pd.DataFrame, pd.DataFrame, QualityReport]:
    """Split ``df`` into (passed, quarantined-with-reason, report)."""
    failed_any = pd.Series(False, index=df.index)
    reasons = pd.Series("", index=df.index)
    counts: dict[str, int] = {}
    for exp in expectations:
        mask = exp.failures(df)
        counts[exp.name] = int(mask.sum())
        reasons = reasons.where(~mask | (reasons != ""), exp.name)
        failed_any |= mask
    quarantined = df[failed_any].assign(_dq_reason=reasons[failed_any])
    passed = df[~failed_any]
    return passed, quarantined, QualityReport(len(df), len(passed), counts)
