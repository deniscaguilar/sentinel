"""Adapter MQTT — implementa EventPublisher publicando no tópico
sites/{site_id}/events via MQTT/TLS para AWS IoT Core (RF05).

`received_at` é exigido pelo schema do envelope (event-envelope-schema.json,
event-ingestion-service) como string date-time, mas é sempre sobrescrito
pelo event-ingestion-service com o instante de recebimento no SQS de entrada
(decisão já registrada em specs/progress.md ao implementar aquele serviço) —
aqui preenchemos com `detected_at` apenas para satisfazer o schema no
transporte; nunca é o valor usado a jusante.
"""
from __future__ import annotations

import json
from dataclasses import asdict
from typing import Any

import paho.mqtt.client as mqtt

from edge_agent.domain.detection import DetectionEvent

_QOS_AT_LEAST_ONCE = 1


class MqttPublishError(Exception):
    """Falha ao publicar via MQTT. Quem chama decide o que fazer (ex.:
    ResilientEventPublisher enfileira localmente, RF07)."""


class MqttEventPublisher:
    """Recebe uma conexão MQTT já estabelecida (ver mqtt_client.connect) —
    não abre conexão própria, para compartilhar a mesma sessão TLS usada
    pela telemetria de saúde (RF08)."""

    def __init__(self, client: mqtt.Client) -> None:
        self._client = client

    def publish(self, event: DetectionEvent) -> None:
        topic = f"sites/{event.site_id}/events"
        payload = _event_to_json(event)
        result = self._client.publish(topic, payload, qos=_QOS_AT_LEAST_ONCE)
        if result.rc != mqtt.MQTT_ERR_SUCCESS:
            raise MqttPublishError(f"Publicação MQTT falhou (rc={result.rc}) para {topic}")


def _event_to_json(event: DetectionEvent) -> str:
    payload: dict[str, Any] = asdict(event)
    payload["event_id"] = str(event.event_id)
    payload["site_id"] = str(event.site_id)
    payload["camera_id"] = str(event.camera_id)
    payload["gateway_id"] = str(event.gateway_id)
    payload["event_type"] = event.event_type.value
    payload["detected_at"] = event.detected_at.isoformat()
    payload["received_at"] = event.detected_at.isoformat()
    return json.dumps(payload)
