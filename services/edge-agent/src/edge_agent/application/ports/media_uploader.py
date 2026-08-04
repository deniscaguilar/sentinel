"""Port de upload de mídia — implementado por infrastructure.storage (S3)."""
from typing import Protocol
from uuid import UUID


class MediaUploader(Protocol):
    def upload_clip(self, event_id: UUID, file_path: str) -> str:
        """Retorna a referência de mídia (ex.: s3://...) após upload."""
        ...
