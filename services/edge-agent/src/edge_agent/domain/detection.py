"""Entidades de domínio — sem dependência de OpenCV, YOLOX, MQTT ou boto3.

Esta é a camada mais interna: nada aqui importa infraestrutura.
"""
from __future__ import annotations

from dataclasses import dataclass, field
from datetime import datetime
from enum import StrEnum
from uuid import UUID


class EventType(StrEnum):
    PERSON_COUNT = "person.count"
    OBJECT_ABANDONED = "object.abandoned"
    PERSON_LOITERING = "person.loitering"
    DEVICE_USAGE_DETECTED = "device_usage.detected"


@dataclass(frozen=True)
class BoundingBox:
    x: float
    y: float
    width: float
    height: float

    def centroid(self) -> tuple[float, float]:
        return (self.x + self.width / 2, self.y + self.height / 2)


@dataclass(frozen=True)
class Frame:
    """Um frame capturado de uma câmera, pronto para inferência."""
    camera_id: UUID
    captured_at: datetime
    image: object  # array-like (ex.: numpy.ndarray) — tipado na borda, não no domínio


@dataclass(frozen=True)
class RawDetection:
    """Saída bruta do modelo de detecção, antes de virar um DetectionEvent."""
    object_class: str
    confidence: float
    bbox: BoundingBox


@dataclass(frozen=True)
class DetectionEvent:
    """Evento pronto para publicação — corresponde ao envelope definido em
    specs/00-overview.md."""
    schema_version: str
    event_id: UUID
    event_type: EventType
    site_id: UUID
    camera_id: UUID
    gateway_id: UUID
    detected_at: datetime
    confidence: float
    metadata: dict[str, object] = field(default_factory=dict)
    media_ref: str | None = None
