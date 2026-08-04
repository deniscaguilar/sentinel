"""Utilitário geométrico puro compartilhado por domain.zone e domain.tracking."""
from __future__ import annotations


def distance(a: tuple[float, float], b: tuple[float, float]) -> float:
    squared_distance: float = (a[0] - b[0]) ** 2 + (a[1] - b[1]) ** 2
    return float(squared_distance**0.5)
