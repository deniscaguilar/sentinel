"""Modelo de configuração do gateway — schema YAML descrito em
specs/01-edge-agent-spec.md, seção "Configuração esperada".

Alguns campos abaixo (chave privada e CA do MQTT, thresholds de negócio,
caminho do modelo ONNX, diretórios de fila local) não aparecem no exemplo
mínimo do spec, mas são necessários para montar os adapters concretos —
specs listam requisitos funcionais, não a lista exaustiva de configuração
(ver CLAUDE.md, seção "Dependências já adicionadas").
"""
from __future__ import annotations

from uuid import UUID

from pydantic import BaseModel, Field


class ZoneConfig(BaseModel):
    id: str
    polygon: list[tuple[float, float]]


class CameraConfig(BaseModel):
    camera_id: UUID
    rtsp_url: str
    zones: list[ZoneConfig] = Field(default_factory=list)


class MqttConfig(BaseModel):
    broker: str
    port: int = 8883
    cert_path: str
    key_path: str
    ca_path: str


class MediaServiceConfig(BaseModel):
    url: str
    auth_token: str


class ThresholdsConfig(BaseModel):
    loitering_seconds: float = 300.0
    abandoned_object_seconds: float = 180.0
    detection_confidence: float = 0.35
    nms: float = 0.45


class StorageConfig(BaseModel):
    clip_output_dir: str = "/var/lib/edge-agent/clips"
    event_queue_path: str = "/var/lib/edge-agent/queue/events.jsonl"
    upload_queue_path: str = "/var/lib/edge-agent/queue/uploads.jsonl"


class GatewayConfig(BaseModel):
    gateway_id: UUID
    site_id: UUID
    cameras: list[CameraConfig]
    mqtt: MqttConfig
    media_service: MediaServiceConfig
    model_path: str
    thresholds: ThresholdsConfig = Field(default_factory=ThresholdsConfig)
    storage: StorageConfig = Field(default_factory=StorageConfig)
