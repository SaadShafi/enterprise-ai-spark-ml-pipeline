"""Pipeline endpoints."""

from __future__ import annotations

import os
import tempfile
from functools import lru_cache
from pathlib import Path

from fastapi import APIRouter
from pydantic import BaseModel, ConfigDict, Field

from sparkml.pipeline.lakehouse import Lakehouse, RunRecord
from sparkml.pipeline.raw import generate_raw


class RunIn(BaseModel):
    model_config = ConfigDict(extra="forbid")

    batch_id: str = Field(pattern=r"^[A-Za-z0-9_-]{1,64}$")
    rows: int = Field(default=2_000, ge=100, le=200_000)
    seed: int = Field(default=1, ge=0, le=1_000_000)


@lru_cache(maxsize=1)
def lakehouse() -> Lakehouse:
    root = os.environ.get("ML_LAKEHOUSE_DIR") or tempfile.mkdtemp(prefix="lakehouse-")
    return Lakehouse(Path(root))


def build_router() -> APIRouter:
    router = APIRouter(prefix="/v1/pipeline")

    @router.post("/runs")
    def run(body: RunIn) -> RunRecord:
        return lakehouse().run(generate_raw(n=body.rows, seed=body.seed), body.batch_id)

    @router.get("/runs")
    def runs() -> list[dict[str, object]]:
        return lakehouse().history()

    return router
