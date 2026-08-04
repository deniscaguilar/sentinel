"""Fila local em disco para uploads de mídia pendentes (RF04, RF06, RF07) —
mesmo racional de persistência que LocalEventQueue.
"""
from __future__ import annotations

import json
import os
import threading
from typing import Any
from uuid import UUID


class LocalMediaUploadQueue:
    def __init__(self, queue_file_path: str) -> None:
        self._queue_file_path = queue_file_path
        self._lock = threading.Lock()
        directory = os.path.dirname(queue_file_path)
        if directory:
            os.makedirs(directory, exist_ok=True)
        if not os.path.exists(queue_file_path):
            open(queue_file_path, "a").close()

    def enqueue(self, event_id: UUID, file_path: str) -> None:
        with self._lock, open(self._queue_file_path, "a") as queue_file:
            queue_file.write(json.dumps({"event_id": str(event_id), "file_path": file_path}) + "\n")

    def pending(self) -> list[tuple[UUID, str]]:
        with self._lock:
            return self._read_all()

    def remove(self, event_id: UUID) -> None:
        with self._lock:
            remaining = [item for item in self._read_all() if item[0] != event_id]
            with open(self._queue_file_path, "w") as queue_file:
                for item_event_id, item_file_path in remaining:
                    entry: dict[str, Any] = {
                        "event_id": str(item_event_id),
                        "file_path": item_file_path,
                    }
                    queue_file.write(json.dumps(entry) + "\n")

    def _read_all(self) -> list[tuple[UUID, str]]:
        with open(self._queue_file_path) as queue_file:
            lines = [line for line in queue_file if line.strip()]
        entries = [json.loads(line) for line in lines]
        return [(UUID(entry["event_id"]), entry["file_path"]) for entry in entries]
