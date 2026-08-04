from edge_agent.domain.detection import BoundingBox


def test_bounding_box_centroid() -> None:
    bbox = BoundingBox(x=0.2, y=0.4, width=0.1, height=0.2)
    assert bbox.centroid() == (0.25, 0.5)
