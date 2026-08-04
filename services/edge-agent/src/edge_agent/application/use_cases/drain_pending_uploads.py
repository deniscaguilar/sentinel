"""Caso de uso: drena a fila local de clipes/snapshots pendentes de upload
(RF04, RF06, RF07). Clipes são sempre enfileirados primeiro (upload
assíncrono) — este caso de uso é chamado periodicamente (ver main.py) para
tentar o envio e limpar a fila conforme os uploads forem concluídos.
"""
from __future__ import annotations

import logging

from edge_agent.application.ports.media_upload_queue import MediaUploadQueue
from edge_agent.application.ports.media_uploader import MediaUploader

logger = logging.getLogger(__name__)


class DrainPendingUploadsUseCase:
    def __init__(self, queue: MediaUploadQueue, uploader: MediaUploader) -> None:
        self._queue = queue
        self._uploader = uploader

    def execute(self) -> int:
        """Tenta enviar cada item pendente; remove da fila em caso de
        sucesso e mantém enfileirado em caso de falha, para nova tentativa
        numa próxima chamada. Retorna a quantidade de uploads concluídos.
        """
        uploaded = 0
        for event_id, file_path in self._queue.pending():
            try:
                self._uploader.upload_clip(event_id, file_path)
            except Exception:
                logger.warning(
                    "Falha ao enviar upload pendente %s, mantido na fila para nova tentativa",
                    event_id,
                    exc_info=True,
                )
                continue
            self._queue.remove(event_id)
            uploaded += 1
        return uploaded
