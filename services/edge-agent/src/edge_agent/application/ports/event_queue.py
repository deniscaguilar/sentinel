"""Port de fila local de eventos pendentes de publicação (RF07) —
implementado por infrastructure.queue.
"""
from typing import Protocol
from uuid import UUID

from edge_agent.domain.detection import DetectionEvent


class EventQueue(Protocol):
    def enqueue(self, event: DetectionEvent) -> None: ...

    def pending(self) -> list[DetectionEvent]: ...

    def remove(self, event_id: UUID) -> None: ...
