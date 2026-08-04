"""RF05 + RF07: publish deve cair para a fila local quando o delegate falha,
e drain_pending deve esvaziar a fila quando o delegate volta a funcionar.
"""
from datetime import UTC, datetime
from uuid import UUID, uuid4

from edge_agent.domain.detection import DetectionEvent, EventType
from edge_agent.infrastructure.messaging.resilient_event_publisher import ResilientEventPublisher


class FakeQueue:
    def __init__(self) -> None:
        self._events: list[DetectionEvent] = []

    def enqueue(self, event: DetectionEvent) -> None:
        self._events.append(event)

    def pending(self) -> list[DetectionEvent]:
        return list(self._events)

    def remove(self, event_id: UUID) -> None:
        self._events = [e for e in self._events if e.event_id != event_id]


class FailingPublisher:
    def __init__(self, fail: bool) -> None:
        self.fail = fail
        self.published: list[DetectionEvent] = []

    def publish(self, event: DetectionEvent) -> None:
        if self.fail:
            raise ConnectionError("mqtt indisponível")
        self.published.append(event)


def _event() -> DetectionEvent:
    return DetectionEvent(
        schema_version="1.0",
        event_id=uuid4(),
        event_type=EventType.PERSON_COUNT,
        site_id=uuid4(),
        camera_id=uuid4(),
        gateway_id=uuid4(),
        detected_at=datetime.now(UTC),
        confidence=1.0,
        metadata={"count": 1, "zone_id": None},
    )


def test_publish_falls_back_to_queue_when_delegate_fails() -> None:
    delegate = FailingPublisher(fail=True)
    queue = FakeQueue()
    publisher = ResilientEventPublisher(delegate, queue)
    event = _event()

    publisher.publish(event)

    assert delegate.published == []
    assert queue.pending() == [event]


def test_publish_does_not_enqueue_when_delegate_succeeds() -> None:
    delegate = FailingPublisher(fail=False)
    queue = FakeQueue()
    publisher = ResilientEventPublisher(delegate, queue)
    event = _event()

    publisher.publish(event)

    assert delegate.published == [event]
    assert queue.pending() == []


def test_drain_pending_flushes_queue_once_delegate_recovers() -> None:
    delegate = FailingPublisher(fail=True)
    queue = FakeQueue()
    publisher = ResilientEventPublisher(delegate, queue)
    event = _event()
    publisher.publish(event)

    delegate.fail = False
    drained = publisher.drain_pending()

    assert drained == 1
    assert queue.pending() == []
    assert delegate.published == [event]


def test_drain_pending_stops_at_first_failure_and_keeps_remaining_queued() -> None:
    delegate = FailingPublisher(fail=True)
    queue = FakeQueue()
    publisher = ResilientEventPublisher(delegate, queue)
    first, second = _event(), _event()
    publisher.publish(first)
    publisher.publish(second)

    drained = publisher.drain_pending()

    assert drained == 0
    assert queue.pending() == [first, second]
