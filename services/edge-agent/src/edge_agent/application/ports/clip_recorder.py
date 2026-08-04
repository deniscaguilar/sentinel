"""Port de gravação de evidência local (RF04) — implementado por
infrastructure.storage. Recebe o `Frame` do momento do evento porque é dali
que os pixels a gravar (snapshot ou, futuramente, clipe) vêm — ver
specs/progress.md (log de decisões) sobre o escopo de clipe de vídeo.
"""
from typing import Protocol
from uuid import UUID

from edge_agent.domain.detection import Frame


class ClipRecorder(Protocol):
    def record_clip(self, event_id: UUID, frame: Frame) -> str:
        """Grava evidência local (snapshot ou clipe) para o evento e
        retorna o caminho do arquivo gravado."""
        ...
