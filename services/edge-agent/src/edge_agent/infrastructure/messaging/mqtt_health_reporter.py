"""Adapter MQTT — implementa HealthReporter publicando telemetria de saúde
para o device-fleet-service (RF08), no tópico gateways/{gateway_id}/health.

Compartilha a mesma conexão MQTT usada por MqttEventPublisher (ver
mqtt_client.connect) — um único gateway não precisa de duas sessões TLS
com o AWS IoT Core.
"""
from __future__ import annotations

import json
from dataclasses import asdict
from typing import Any

import paho.mqtt.client as mqtt

from edge_agent.domain.health import HealthStatus
from edge_agent.infrastructure.messaging.mqtt_event_publisher import MqttPublishError

_QOS_AT_LEAST_ONCE = 1


class MqttHealthReporter:
    def __init__(self, client: mqtt.Client) -> None:
        self._client = client

    def report(self, status: HealthStatus) -> None:
        topic = f"gateways/{status.gateway_id}/health"
        payload = _status_to_json(status)
        result = self._client.publish(topic, payload, qos=_QOS_AT_LEAST_ONCE)
        if result.rc != mqtt.MQTT_ERR_SUCCESS:
            raise MqttPublishError(
                f"Publicação de telemetria falhou (rc={result.rc}) para {topic}"
            )


def _status_to_json(status: HealthStatus) -> str:
    payload: dict[str, Any] = asdict(status)
    payload["gateway_id"] = str(status.gateway_id)
    payload["reported_at"] = status.reported_at.isoformat()
    payload["cameras"] = [
        {**asdict(camera), "camera_id": str(camera.camera_id)} for camera in status.cameras
    ]
    return json.dumps(payload)
