from edge_agent.domain.zone import Point, Zone

_UNIT_SQUARE = (Point(0, 0), Point(1, 0), Point(1, 1), Point(0, 1))


def test_zone_contains_point_inside_polygon() -> None:
    zone = Zone(zone_id="area_restrita_01", polygon=_UNIT_SQUARE)
    assert zone.contains(0.5, 0.5) is True


def test_zone_does_not_contain_point_outside_polygon() -> None:
    zone = Zone(zone_id="area_restrita_01", polygon=_UNIT_SQUARE)
    assert zone.contains(5.0, 5.0) is False
