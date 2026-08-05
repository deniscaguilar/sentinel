"""Adapter MQTT — implementa HealthReporter publicando telemetria de saúde
para o device-fleet-service (RF08), no tópico
sites/{site_id}/gateways/{gateway_id}/telemetry — contrato definido pelo
device-fleet-service (TelemetryEnvelopeParser, specs/progress.md): payload
{gateway_id, cpu_pct, gpu_pct, fps, cameras_connected, timestamp}.
`timestamp` precisa terminar em "Z" (java.time.Instant.parse não aceita o
sufixo "+00:00" que datetime.isoformat() produz para UTC).

Compartilha a mesma conexão MQTT usada por MqttEventPublisher (ver
mqtt_client.connect) — um único gateway não precisa de duas sessões TLS
com o AWS IoT Core.
"""
from __future__ import annotations

import json
from typing import Any
from uuid import UUID

import paho.mqtt.client as mqtt

from edge_agent.domain.health import HealthStatus
from edge_agent.infrastructure.messaging.mqtt_event_publisher import MqttPublishError

_QOS_AT_LEAST_ONCE = 1


class MqttHealthReporter:
    def __init__(self, client: mqtt.Client, site_id: UUID) -> None:
        self._client = client
        self._site_id = site_id

    def report(self, status: HealthStatus) -> None:
        topic = f"sites/{self._site_id}/gateways/{status.gateway_id}/telemetry"
        payload = _status_to_json(status)
        result = self._client.publish(topic, payload, qos=_QOS_AT_LEAST_ONCE)
        if result.rc != mqtt.MQTT_ERR_SUCCESS:
            raise MqttPublishError(
                f"Publicação de telemetria falhou (rc={result.rc}) para {topic}"
            )


def _status_to_json(status: HealthStatus) -> str:
    cameras_connected = sum(1 for camera in status.cameras if camera.connected)
    payload: dict[str, Any] = {
        "gateway_id": str(status.gateway_id),
        "cpu_pct": status.cpu_percent,
        "gpu_pct": status.gpu_percent,
        "fps": status.inference_fps,
        "cameras_connected": cameras_connected,
        "timestamp": status.reported_at.isoformat().replace("+00:00", "Z"),
    }
    return json.dumps(payload)
