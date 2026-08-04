"""Zonas poligonais configuradas por câmera (specs/01-edge-agent-spec.md) —
usadas tanto para contagem de pessoas por área quanto para permanência em
área restrita (loitering). Puro: só dataclasses e aritmética, sem OpenCV.
"""
from __future__ import annotations

from dataclasses import dataclass


@dataclass(frozen=True)
class Point:
    x: float
    y: float


@dataclass(frozen=True)
class Zone:
    """Zona poligonal configurada para uma câmera.

    O mesmo polígono é usado tanto para contagem de pessoas na zona quanto
    para detecção de permanência (loitering) — o spec não distingue "zona de
    contagem" de "área restrita" no schema de configuração (ver
    specs/01-edge-agent-spec.md, seção "Configuração esperada"), então cada
    zona configurada participa dos dois cálculos.
    """

    zone_id: str
    polygon: tuple[Point, ...]

    def contains(self, x: float, y: float) -> bool:
        """Point-in-polygon via ray casting. Sem dependência de OpenCV/numpy."""
        inside = False
        n = len(self.polygon)
        j = n - 1
        for i in range(n):
            xi, yi = self.polygon[i].x, self.polygon[i].y
            xj, yj = self.polygon[j].x, self.polygon[j].y
            crosses = (yi > y) != (yj > y)
            if crosses:
                x_intersect = (xj - xi) * (y - yi) / (yj - yi) + xi
                if x < x_intersect:
                    inside = not inside
            j = i
        return inside
