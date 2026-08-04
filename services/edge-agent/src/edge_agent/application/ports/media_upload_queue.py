"""Port de fila local de uploads pendentes (RF04, RF06, RF07) —
implementado por infrastructure.queue.
"""
from typing import Protocol
from uuid import UUID


class MediaUploadQueue(Protocol):
    def enqueue(self, event_id: UUID, file_path: str) -> None: ...

    def pending(self) -> list[tuple[UUID, str]]: ...

    def remove(self, event_id: UUID) -> None: ...
