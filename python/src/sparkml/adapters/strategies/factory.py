"""Chooses the model strategy served by /v1/predict."""

from sparkml.adapters.strategies.baseline import BaselineStrategy
from sparkml.domain.ports import ModelStrategy


def build_strategy() -> ModelStrategy:
    return BaselineStrategy()
