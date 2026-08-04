"""RF07: a fila local de eventos precisa sobreviver como estado em disco —
estes testes tocam o sistema de arquivos de verdade (tmp_path), por isso
vivem em tests/integration (ver specs/architecture-patterns.md).
"""
from datetime import UTC, datetime
from pathlib import Path
from uuid import uuid4

from edge_agent.domain.detection import DetectionEvent, EventType
from edge_agent.infrastructure.queue.local_event_queue import LocalEventQueue


def _event() -> DetectionEvent:
    return DetectionEvent(
        schema_version="1.0",
        event_id=uuid4(),
        event_type=EventType.OBJECT_ABANDONED,
        site_id=uuid4(),
        camera_id=uuid4(),
        gateway_id=uuid4(),
        detected_at=datetime.now(UTC),
        confidence=0.9,
        metadata={
            "object_class": "mochila",
            "location_x": 0.4,
            "location_y": 0.5,
            "stationary_seconds": 200,
            "bbox": [0.1, 0.2, 0.3, 0.4],
        },
    )


def test_enqueue_and_pending_round_trip(tmp_path: Path) -> None:
    queue = LocalEventQueue(str(tmp_path / "events.jsonl"))
    event = _event()

    queue.enqueue(event)

    assert queue.pending() == [event]


def test_queue_persists_across_instances(tmp_path: Path) -> None:
    queue_file = str(tmp_path / "events.jsonl")
    event = _event()
    LocalEventQueue(queue_file).enqueue(event)

    reloaded = LocalEventQueue(queue_file)

    assert reloaded.pending() == [event]


def test_remove_deletes_only_matching_event(tmp_path: Path) -> None:
    queue = LocalEventQueue(str(tmp_path / "events.jsonl"))
    kept = _event()
    removed = _event()
    queue.enqueue(kept)
    queue.enqueue(removed)

    queue.remove(removed.event_id)

    assert queue.pending() == [kept]
