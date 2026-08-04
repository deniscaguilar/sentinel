"""Adapter de evidência local — implementa ClipRecorder (RF04).

RF04 permite "clipe curto (5-15s) ou snapshot" como evidência. Esta
implementação cobre a alternativa de snapshot (grava o frame do momento do
evento como JPEG). Um clipe de vídeo completo exige um buffer circular de
frames alimentado continuamente, independente da cadência de inferência
amostrada (RF02 roda a cada 3-5 frames) — fora do escopo desta sessão,
registrado em specs/progress.md (log de decisões) como ponto de evolução.
"""
from __future__ import annotations

import os
from typing import cast
from uuid import UUID

import cv2
import numpy as np
import numpy.typing as npt

from edge_agent.domain.detection import Frame


class SnapshotClipRecorder:
    def __init__(self, output_dir: str) -> None:
        self._output_dir = output_dir
        os.makedirs(output_dir, exist_ok=True)

    def record_clip(self, event_id: UUID, frame: Frame) -> str:
        image = cast(npt.NDArray[np.uint8], frame.image)
        file_path = os.path.join(self._output_dir, f"{event_id}.jpg")
        cv2.imwrite(file_path, image)
        return file_path
