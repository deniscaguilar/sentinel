from datetime import UTC, datetime, timedelta

from edge_agent.domain.detection import BoundingBox, RawDetection
from edge_agent.domain.tracking import AbandonedObjectSignal, LoiteringSignal, ObjectTracker
from edge_agent.domain.zone import Point, Zone

_ZONE = Zone(
    zone_id="area_restrita_01",
    polygon=(Point(0, 0), Point(1, 0), Point(1, 1), Point(0, 1)),
)
_START = datetime(2026, 1, 1, tzinfo=UTC)


def _person(x: float) -> RawDetection:
    return RawDetection(object_class="person", confidence=0.9, bbox=BoundingBox(x, 0.5, 0.05, 0.05))


def test_loitering_signal_fires_once_after_threshold() -> None:
    tracker = ObjectTracker(
        zones=(_ZONE,),
        loitering_threshold_seconds=100.0,
        abandoned_threshold_seconds=180.0,
        trackable_object_classes=frozenset({"person"}),
    )
    inside = _person(0.5)

    assert tracker.update([inside], _START) == []

    signals = tracker.update([inside], _START + timedelta(seconds=101))
    assert len(signals) == 1
    assert isinstance(signals[0], LoiteringSignal)
    assert signals[0].zone_id == "area_restrita_01"
    assert signals[0].duration_seconds >= 100.0

    # não repete o alerta enquanto a pessoa permanece na zona
    assert tracker.update([inside], _START + timedelta(seconds=150)) == []


def test_loitering_can_fire_again_after_leaving_and_reentering_zone() -> None:
    tracker = ObjectTracker(
        zones=(_ZONE,),
        loitering_threshold_seconds=100.0,
        abandoned_threshold_seconds=180.0,
        trackable_object_classes=frozenset({"person"}),
    )
    # bbox.x + width/2 (0.025) é o centroide usado pelo point-in-polygon —
    # 0.945 -> centroide 0.97 (dentro da zona [0,1]); 0.995 -> centroide 1.02
    # (fora), com deslocamento de 0.05 entre os dois (abaixo do limiar de
    # correspondência de track, 0.08), garantindo que caem no mesmo track.
    inside = _person(0.945)
    outside = _person(0.995)

    tracker.update([inside], _START)
    first = tracker.update([inside], _START + timedelta(seconds=101))
    assert len(first) == 1

    tracker.update([outside], _START + timedelta(seconds=105))
    tracker.update([inside], _START + timedelta(seconds=106))
    second = tracker.update([inside], _START + timedelta(seconds=210))

    assert len(second) == 1
    assert isinstance(second[0], LoiteringSignal)


def test_abandoned_object_signal_fires_once_after_threshold() -> None:
    tracker = ObjectTracker(
        zones=(),
        loitering_threshold_seconds=300.0,
        abandoned_threshold_seconds=180.0,
        trackable_object_classes=frozenset({"mochila"}),
    )
    bag = RawDetection(
        object_class="mochila", confidence=0.8, bbox=BoundingBox(0.4, 0.6, 0.05, 0.05)
    )

    assert tracker.update([bag], _START) == []

    signals = tracker.update([bag], _START + timedelta(seconds=181))
    assert len(signals) == 1
    assert isinstance(signals[0], AbandonedObjectSignal)
    assert signals[0].object_class == "mochila"
    assert signals[0].stationary_seconds >= 180.0

    assert tracker.update([bag], _START + timedelta(seconds=200)) == []


def test_abandoned_object_clock_resets_when_object_moves() -> None:
    tracker = ObjectTracker(
        zones=(),
        loitering_threshold_seconds=300.0,
        abandoned_threshold_seconds=50.0,
        trackable_object_classes=frozenset({"mochila"}),
    )
    still = RawDetection(
        object_class="mochila", confidence=0.8, bbox=BoundingBox(0.4, 0.6, 0.05, 0.05)
    )
    moved = RawDetection(
        object_class="mochila", confidence=0.8, bbox=BoundingBox(0.45, 0.6, 0.05, 0.05)
    )

    tracker.update([still], _START)
    tracker.update([moved], _START + timedelta(seconds=60))

    assert tracker.update([moved], _START + timedelta(seconds=90)) == []

    signals = tracker.update([moved], _START + timedelta(seconds=111))
    assert len(signals) == 1
    assert isinstance(signals[0], AbandonedObjectSignal)


def test_person_never_generates_abandoned_signal() -> None:
    tracker = ObjectTracker(
        zones=(),
        loitering_threshold_seconds=300.0,
        abandoned_threshold_seconds=1.0,
        trackable_object_classes=frozenset({"person"}),
    )
    still_person = _person(0.5)

    tracker.update([still_person], _START)
    signals = tracker.update([still_person], _START + timedelta(seconds=100))

    assert not any(isinstance(s, AbandonedObjectSignal) for s in signals)
