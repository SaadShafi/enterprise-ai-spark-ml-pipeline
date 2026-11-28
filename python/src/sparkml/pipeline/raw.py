"""Synthetic raw taxi trips with realistic data-quality problems."""

from __future__ import annotations

import numpy as np
import pandas as pd

ZONES = ("Manhattan", "Brooklyn", "Queens", "Bronx", "Staten Island", "Airport")
PAYMENT_TYPES = ("card", "cash")


def generate_raw(n: int = 5_000, seed: int = 5, day: str = "2026-01-15") -> pd.DataFrame:
    rng = np.random.default_rng(seed)
    start = pd.Timestamp(day)
    pickup = start + pd.to_timedelta(rng.integers(0, 24 * 3600, n), unit="s")
    distance = rng.gamma(2.0, 1.6, n)
    duration_min = distance * rng.uniform(2.5, 5.0, n) + rng.uniform(1, 6, n)
    fare = 3.0 + 2.5 * distance + 0.4 * duration_min
    payment = rng.choice(PAYMENT_TYPES, n, p=[0.75, 0.25])
    tip = np.where(payment == "card", fare * rng.uniform(0.1, 0.25, n), 0.0)
    df = pd.DataFrame(
        {
            "trip_id": [f"T{seed:03d}{i:07d}" for i in range(n)],
            "pickup_at": pickup.astype(str),
            "dropoff_at": (pickup + pd.to_timedelta(duration_min, unit="m")).astype(str),
            "zone": rng.choice(ZONES, n),
            "distance_km": distance.round(2),
            "fare": fare.round(2),
            "tip": tip.round(2),
            "payment_type": payment,
        }
    )
    # inject dirt
    k = max(n // 50, 1)
    df.loc[rng.choice(n, k, replace=False), "fare"] = -5.0
    df.loc[rng.choice(n, k, replace=False), "zone"] = None
    df.loc[rng.choice(n, k, replace=False), "distance_km"] = 900.0
    df.loc[rng.choice(n, k, replace=False), "pickup_at"] = "not-a-date"
    df.loc[rng.choice(n, k, replace=False), "payment_type"] = "crypto"
    return pd.concat([df, df.sample(k, random_state=seed)], ignore_index=True)  # duplicates
