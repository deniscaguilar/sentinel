from pathlib import Path
from uuid import uuid4

from edge_agent.infrastructure.queue.local_media_upload_queue import LocalMediaUploadQueue


def test_enqueue_and_pending_round_trip(tmp_path: Path) -> None:
    queue = LocalMediaUploadQueue(str(tmp_path / "uploads.jsonl"))
    event_id = uuid4()

    queue.enqueue(event_id, "/var/lib/edge-agent/clips/x.jpg")

    assert queue.pending() == [(event_id, "/var/lib/edge-agent/clips/x.jpg")]


def test_remove_deletes_only_matching_item(tmp_path: Path) -> None:
    queue = LocalMediaUploadQueue(str(tmp_path / "uploads.jsonl"))
    kept_id, removed_id = uuid4(), uuid4()
    queue.enqueue(kept_id, "/tmp/kept.jpg")
    queue.enqueue(removed_id, "/tmp/removed.jpg")

    queue.remove(removed_id)

    assert queue.pending() == [(kept_id, "/tmp/kept.jpg")]
