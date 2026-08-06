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
    # auth_service_url + auth_refresh_token alimentam RefreshingTokenProvider
    # (infrastructure/auth) — RF06 usa um refresh token de longa duração
    # (obtido uma vez, via login humano de uma conta de serviço) em vez de um
    # access token estático de curta duração (15min de TTL), que expiraria
    # após pouco tempo de uptime do gateway. Ver storage.auth_refresh_token_path.
    auth_service_url: str
    auth_refresh_token: str


class ThresholdsConfig(BaseModel):
    loitering_seconds: float = 300.0
    abandoned_object_seconds: float = 180.0
    detection_confidence: float = 0.35
    nms: float = 0.45


class StorageConfig(BaseModel):
    clip_output_dir: str = "/var/lib/edge-agent/clips"
    event_queue_path: str = "/var/lib/edge-agent/queue/events.jsonl"
    upload_queue_path: str = "/var/lib/edge-agent/queue/uploads.jsonl"
    # Refresh token é rotacionado a cada uso (RefreshTokenUseCase do
    # auth-service revoga o antigo e emite um novo par) — precisa ser
    # persistido localmente para sobreviver a um restart do edge-agent; sem
    # isso, um restart tentaria reusar um refresh token já revogado.
    auth_refresh_token_path: str = "/var/lib/edge-agent/auth/refresh_token"


class GatewayConfig(BaseModel):
    gateway_id: UUID
    site_id: UUID
    cameras: list[CameraConfig]
    mqtt: MqttConfig
    media_service: MediaServiceConfig
    model_path: str
    # Ordem de preferência de execution providers do ONNX Runtime (RNF01,
    # Jetson Orin Nano) — o default preserva o comportamento anterior
    # (CPU-only) para quem não tiver GPU/TensorRT disponível. Providers
    # indisponíveis no ambiente são ignorados (ver YoloxOnnxDetector).
    model_providers: list[str] = Field(default_factory=lambda: ["CPUExecutionProvider"])
    thresholds: ThresholdsConfig = Field(default_factory=ThresholdsConfig)
    storage: StorageConfig = Field(default_factory=StorageConfig)
