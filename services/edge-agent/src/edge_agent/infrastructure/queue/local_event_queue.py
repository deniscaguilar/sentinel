"""Fila local em disco para eventos pendentes de publicação (RF07) — usada
pelo ResilientEventPublisher quando o MQTT está indisponível. Persistida
como JSON Lines para sobreviver a reinícios do processo (queda de energia,
restart do gateway) sem perder eventos — RNF02 exige resiliência a até 24h
de queda de internet.
"""
from __future__ import annotations

import json
import os
import threading
from datetime import datetime
from typing import Any
from uuid import UUID

from edge_agent.domain.detection import DetectionEvent, EventType


class LocalEventQueue:
    def __init__(self, queue_file_path: str) -> None:
        self._queue_file_path = queue_file_path
        self._lock = threading.Lock()
        directory = os.path.dirname(queue_file_path)
        if directory:
            os.makedirs(directory, exist_ok=True)
        if not os.path.exists(queue_file_path):
            open(queue_file_path, "a").close()

    def enqueue(self, event: DetectionEvent) -> None:
        with self._lock, open(self._queue_file_path, "a") as queue_file:
            queue_file.write(json.dumps(_event_to_dict(event)) + "\n")

    def pending(self) -> list[DetectionEvent]:
        with self._lock:
            return self._read_all()

    def remove(self, event_id: UUID) -> None:
        with self._lock:
            remaining = [event for event in self._read_all() if event.event_id != event_id]
            with open(self._queue_file_path, "w") as queue_file:
                for event in remaining:
                    queue_file.write(json.dumps(_event_to_dict(event)) + "\n")

    def _read_all(self) -> list[DetectionEvent]:
        with open(self._queue_file_path) as queue_file:
            lines = [line for line in queue_file if line.strip()]
        return [_event_from_dict(json.loads(line)) for line in lines]


def _event_to_dict(event: DetectionEvent) -> dict[str, Any]:
    return {
        "schema_version": event.schema_version,
        "event_id": str(event.event_id),
        "event_type": event.event_type.value,
        "site_id": str(event.site_id),
        "camera_id": str(event.camera_id),
        "gateway_id": str(event.gateway_id),
        "detected_at": event.detected_at.isoformat(),
        "confidence": event.confidence,
        "metadata": event.metadata,
        "media_ref": event.media_ref,
    }


def _event_from_dict(payload: dict[str, Any]) -> DetectionEvent:
    return DetectionEvent(
        schema_version=payload["schema_version"],
        event_id=UUID(payload["event_id"]),
        event_type=EventType(payload["event_type"]),
        site_id=UUID(payload["site_id"]),
        camera_id=UUID(payload["camera_id"]),
        gateway_id=UUID(payload["gateway_id"]),
        detected_at=datetime.fromisoformat(payload["detected_at"]),
        confidence=payload["confidence"],
        metadata=payload["metadata"],
        media_ref=payload.get("media_ref"),
    )
