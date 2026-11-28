from pathlib import Path

import pandas as pd
import pytest
from fastapi.testclient import TestClient
from pydantic import SecretStr

from sparkml.adapters.api.app import create_app
from sparkml.config import Settings
from sparkml.pipeline.lakehouse import Lakehouse
from sparkml.pipeline.quality import Expectation, validate
from sparkml.pipeline.raw import generate_raw

TOKEN = "p" * 40


def test_quality_rules_catch_injected_dirt() -> None:
    raw = generate_raw(n=1_000)
    passed, quarantined, report = validate(raw)
    assert report.rows_in == len(raw)
    for rule in (
        "fare_range",
        "zone_not_null",
        "distance_range",
        "pickup_parseable",
        "payment_type_known",
        "trip_id_unique",
    ):
        assert report.failures_by_rule[rule] > 0
    assert len(passed) + len(quarantined) == len(raw)
    assert quarantined["_dq_reason"].ne("").all()
    assert 0.8 < report.pass_rate < 1.0


def test_unknown_expectation_kind() -> None:
    with pytest.raises(ValueError):
        Expectation("x", "fare", "nonsense").failures(pd.DataFrame({"fare": [1]}))


def test_medallion_run_is_idempotent(tmp_path: Path) -> None:
    lake = Lakehouse(tmp_path)
    first = lake.run(generate_raw(n=1_500, seed=2), "batch-1")
    assert first.status == "succeeded"
    assert first.rows_silver > 0 and first.rows_quarantined > 0
    assert first.model_mae is not None and first.model_mae < 2.0
    again = lake.run(generate_raw(n=1_500, seed=2), "batch-1")
    assert again.status == "skipped_duplicate_batch"
    gold = pd.read_parquet(tmp_path / "gold" / "daily_zone_revenue.parquet")
    assert {"day", "zone", "trips", "revenue", "tip_rate"} <= set(gold.columns)
    assert len(lake.history()) == 2


def test_empty_lakehouse(tmp_path: Path) -> None:
    lake = Lakehouse(tmp_path)
    assert lake.silver().empty
    assert lake.history() == []


def test_api(tmp_path: Path, monkeypatch: pytest.MonkeyPatch) -> None:
    from sparkml.adapters.api import routes

    routes.lakehouse.cache_clear()
    monkeypatch.setenv("ML_LAKEHOUSE_DIR", str(tmp_path))
    client = TestClient(create_app(Settings(environment="test", service_token=SecretStr(TOKEN))))
    h = {"X-Service-Token": TOKEN}
    response = client.post("/v1/pipeline/runs", json={"batch_id": "api-1", "rows": 500}, headers=h)
    assert response.status_code == 200
    assert response.json()["status"] == "succeeded"
    assert len(client.get("/v1/pipeline/runs", headers=h).json()) == 1
    bad = client.post("/v1/pipeline/runs", json={"batch_id": "../etc", "rows": 500}, headers=h)
    assert bad.status_code == 422
