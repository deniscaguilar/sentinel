from edge_agent.infrastructure.config.mapper import to_domain_zones
from edge_agent.infrastructure.config.models import ZoneConfig


def test_to_domain_zones_converts_polygon_points() -> None:
    zones = [ZoneConfig(id="area_restrita_01", polygon=[(0, 0), (1, 0), (1, 1), (0, 1)])]

    domain_zones = to_domain_zones(zones)

    assert len(domain_zones) == 1
    assert domain_zones[0].zone_id == "area_restrita_01"
    assert domain_zones[0].contains(0.5, 0.5) is True
