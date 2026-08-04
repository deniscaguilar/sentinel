"""Converte os DTOs de configuração (infrastructure.config.models) para os
tipos de domínio usados pelo caso de uso (domain.zone.Zone) — a fronteira
onde a configuração "achatada" em YAML vira entidade de domínio.
"""
from __future__ import annotations

from edge_agent.domain.zone import Point, Zone
from edge_agent.infrastructure.config.models import ZoneConfig


def to_domain_zones(zones: list[ZoneConfig]) -> tuple[Zone, ...]:
    return tuple(
        Zone(zone_id=zone.id, polygon=tuple(Point(x=x, y=y) for x, y in zone.polygon))
        for zone in zones
    )
