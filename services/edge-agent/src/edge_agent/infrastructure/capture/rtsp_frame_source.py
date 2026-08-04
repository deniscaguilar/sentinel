"""Adapter RTSP — implementa FrameSource usando OpenCV (RF01).

Erros de câmera/rede (stream instável, câmera offline) são tratados aqui,
nunca propagados como exceção genérica para o use_case — ver
specs/architecture-patterns.md. `read_frame()` retorna `None` quando não há
frame disponível (câmera desconectada/reconectando); o chamador decide o que
fazer (pular o ciclo, contar como câmera desconectada na telemetria de
saúde, RF08).
"""
from __future__ import annotations

import logging
from datetime import UTC, datetime
from uuid import UUID

import cv2

from edge_agent.domain.detection import Frame

logger = logging.getLogger(__name__)


class RtspFrameSource:
    def __init__(self, camera_id: UUID, rtsp_url: str) -> None:
        self._camera_id = camera_id
        self._rtsp_url = rtsp_url
        self._capture: cv2.VideoCapture | None = None

    def read_frame(self) -> Frame | None:
        needs_connection = self._capture is None or not self._capture.isOpened()
        if needs_connection and not self._reconnect():
            return None

        assert self._capture is not None
        ok, image = self._capture.read()
        if not ok:
            logger.warning(
                "Falha ao ler frame da câmera %s, será reconectada no próximo ciclo",
                self._camera_id,
            )
            self._capture.release()
            self._capture = None
            return None

        return Frame(camera_id=self._camera_id, captured_at=datetime.now(UTC), image=image)

    def is_connected(self) -> bool:
        return self._capture is not None and self._capture.isOpened()

    def close(self) -> None:
        if self._capture is not None:
            self._capture.release()
            self._capture = None

    def _reconnect(self) -> bool:
        logger.info("Conectando à câmera %s via RTSP", self._camera_id)
        capture = cv2.VideoCapture(self._rtsp_url)
        if not capture.isOpened():
            logger.error("Não foi possível conectar à câmera %s", self._camera_id)
            capture.release()
            return False
        self._capture = capture
        return True
