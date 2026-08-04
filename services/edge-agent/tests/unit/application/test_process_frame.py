from datetime import UTC, datetime, timedelta
from typing import cast
from uuid import UUID, uuid4

from edge_agent.application.use_cases.process_frame import ProcessFrameUseCase
from edge_agent.domain.detection import BoundingBox, DetectionEvent, EventType, Frame, RawDetection
from edge_agent.domain.object_classes import CELL_PHONE, PERSON
from edge_agent.domain.zone import Point, Zone


class FakeDetector:
    def __init__(self, detections: list[RawDetection]) -> None:
        self._detections = detections

    def detect(self, frame: Frame) -> list[RawDetection]:
        return self._detections


class FakePublisher:
    def __init__(self) -> None:
        self.published: list[DetectionEvent] = []

    def publish(self, event: DetectionEvent) -> None:
        self.published.append(event)


class FakeClipRecorder:
    def __init__(self) -> None:
        self.recorded: list[tuple[UUID, Frame]] = []

    def record_clip(self, event_id: UUID, frame: Frame) -> str:
        self.recorded.append((event_id, frame))
        return f"/tmp/{event_id}.jpg"


class FakeMediaQueue:
    def __init__(self) -> None:
        self.enqueued: list[tuple[UUID, str]] = []

    def enqueue(self, event_id: UUID, file_path: str) -> None:
        self.enqueued.append((event_id, file_path))

    def pending(self) -> list[tuple[UUID, str]]:
        return self.enqueued

    def remove(self, event_id: UUID) -> None:
        self.enqueued = [item for item in self.enqueued if item[0] != event_id]


def _frame(camera_id: UUID | None = None, captured_at: datetime | None = None) -> Frame:
    return Frame(
        camera_id=camera_id or uuid4(),
        captured_at=captured_at or datetime.now(UTC),
        image=None,
    )


def test_person_count_without_zones_configured() -> None:
    persons = [
        RawDetection(object_class=PERSON, confidence=0.9, bbox=BoundingBox(0.1, 0.1, 0.1, 0.1)),
        RawDetection(object_class=PERSON, confidence=0.8, bbox=BoundingBox(0.5, 0.5, 0.1, 0.1)),
    ]
    publisher = FakePublisher()
    use_case = ProcessFrameUseCase(
        FakeDetector(persons), publisher, site_id=uuid4(), gateway_id=uuid4()
    )

    events = use_case.execute(_frame())

    count_events = [e for e in events if e.event_type == EventType.PERSON_COUNT]
    assert len(count_events) == 1
    assert count_events[0].metadata == {"count": 2, "zone_id": None}
    assert publisher.published == events


def test_person_count_scoped_per_zone() -> None:
    zone = Zone(
        zone_id="entrada_principal",
        polygon=(Point(0, 0), Point(1, 0), Point(1, 1), Point(0, 1)),
    )
    persons = [
        RawDetection(object_class=PERSON, confidence=0.9, bbox=BoundingBox(0.1, 0.1, 0.1, 0.1)),
        RawDetection(object_class=PERSON, confidence=0.8, bbox=BoundingBox(5.0, 5.0, 0.1, 0.1)),
    ]
    use_case = ProcessFrameUseCase(
        FakeDetector(persons), FakePublisher(), site_id=uuid4(), gateway_id=uuid4(), zones=(zone,)
    )

    events = use_case.execute(_frame())

    count_events = [e for e in events if e.event_type == EventType.PERSON_COUNT]
    assert len(count_events) == 1
    assert count_events[0].metadata == {"count": 1, "zone_id": "entrada_principal"}


def test_no_person_count_event_when_zone_is_empty() -> None:
    zone = Zone(
        zone_id="entrada_principal",
        polygon=(Point(0, 0), Point(1, 0), Point(1, 1), Point(0, 1)),
    )
    use_case = ProcessFrameUseCase(
        FakeDetector([]), FakePublisher(), site_id=uuid4(), gateway_id=uuid4(), zones=(zone,)
    )

    assert use_case.execute(_frame()) == []


def test_device_usage_detected_near_person() -> None:
    person = RawDetection(object_class=PERSON, confidence=0.9, bbox=BoundingBox(0.4, 0.4, 0.2, 0.4))
    phone = RawDetection(
        object_class=CELL_PHONE, confidence=0.7, bbox=BoundingBox(0.48, 0.5, 0.02, 0.02)
    )
    use_case = ProcessFrameUseCase(
        FakeDetector([person, phone]), FakePublisher(), site_id=uuid4(), gateway_id=uuid4()
    )

    events = use_case.execute(_frame())

    device_events = [e for e in events if e.event_type == EventType.DEVICE_USAGE_DETECTED]
    assert len(device_events) == 1
    assert device_events[0].metadata["device_class"] == CELL_PHONE
    assert device_events[0].metadata["person_bbox"] == [0.4, 0.4, 0.2, 0.4]


def test_device_usage_not_detected_when_no_person_nearby() -> None:
    phone = RawDetection(
        object_class=CELL_PHONE, confidence=0.7, bbox=BoundingBox(0.48, 0.5, 0.02, 0.02)
    )
    use_case = ProcessFrameUseCase(
        FakeDetector([phone]), FakePublisher(), site_id=uuid4(), gateway_id=uuid4()
    )

    events = use_case.execute(_frame())

    assert not any(e.event_type == EventType.DEVICE_USAGE_DETECTED for e in events)


def test_loitering_event_emitted_after_threshold() -> None:
    zone = Zone(
        zone_id="area_restrita_01",
        polygon=(Point(0, 0), Point(1, 0), Point(1, 1), Point(0, 1)),
    )
    detection = RawDetection(
        object_class=PERSON, confidence=0.9, bbox=BoundingBox(0.4, 0.4, 0.1, 0.1)
    )
    use_case = ProcessFrameUseCase(
        FakeDetector([detection]),
        FakePublisher(),
        site_id=uuid4(),
        gateway_id=uuid4(),
        zones=(zone,),
        loitering_threshold_seconds=10.0,
    )
    camera_id = uuid4()
    t0 = datetime(2026, 1, 1, tzinfo=UTC)

    first = use_case.execute(_frame(camera_id, t0))
    assert not any(e.event_type == EventType.PERSON_LOITERING for e in first)

    second = use_case.execute(_frame(camera_id, t0 + timedelta(seconds=11)))
    loitering_events = [e for e in second if e.event_type == EventType.PERSON_LOITERING]
    assert len(loitering_events) == 1
    assert loitering_events[0].metadata["zone_id"] == "area_restrita_01"
    assert cast(float, loitering_events[0].metadata["duration_seconds"]) >= 10.0


def test_abandoned_object_event_emitted_after_threshold() -> None:
    bag = RawDetection(
        object_class="mochila", confidence=0.85, bbox=BoundingBox(0.2, 0.3, 0.05, 0.05)
    )
    use_case = ProcessFrameUseCase(
        FakeDetector([bag]),
        FakePublisher(),
        site_id=uuid4(),
        gateway_id=uuid4(),
        abandoned_threshold_seconds=5.0,
    )
    camera_id = uuid4()
    t0 = datetime(2026, 1, 1, tzinfo=UTC)

    use_case.execute(_frame(camera_id, t0))
    events = use_case.execute(_frame(camera_id, t0 + timedelta(seconds=6)))

    abandoned_events = [e for e in events if e.event_type == EventType.OBJECT_ABANDONED]
    assert len(abandoned_events) == 1
    assert abandoned_events[0].metadata["object_class"] == "mochila"
    assert cast(float, abandoned_events[0].metadata["stationary_seconds"]) >= 5.0


def test_person_count_event_does_not_trigger_clip_capture() -> None:
    persons = [
        RawDetection(object_class=PERSON, confidence=0.9, bbox=BoundingBox(0.1, 0.1, 0.1, 0.1))
    ]
    clip_recorder = FakeClipRecorder()
    media_queue = FakeMediaQueue()
    use_case = ProcessFrameUseCase(
        FakeDetector(persons),
        FakePublisher(),
        site_id=uuid4(),
        gateway_id=uuid4(),
        clip_recorder=clip_recorder,
        media_queue=media_queue,
    )

    use_case.execute(_frame())

    assert clip_recorder.recorded == []
    assert media_queue.enqueued == []


def test_device_usage_event_triggers_clip_capture() -> None:
    person = RawDetection(object_class=PERSON, confidence=0.9, bbox=BoundingBox(0.4, 0.4, 0.2, 0.4))
    phone = RawDetection(
        object_class=CELL_PHONE, confidence=0.7, bbox=BoundingBox(0.48, 0.5, 0.02, 0.02)
    )
    clip_recorder = FakeClipRecorder()
    media_queue = FakeMediaQueue()
    use_case = ProcessFrameUseCase(
        FakeDetector([person, phone]),
        FakePublisher(),
        site_id=uuid4(),
        gateway_id=uuid4(),
        clip_recorder=clip_recorder,
        media_queue=media_queue,
    )

    use_case.execute(_frame())

    assert len(clip_recorder.recorded) == 1
    assert len(media_queue.enqueued) == 1
