"""RF08: telemetria precisa bater com o contrato do device-fleet-service
(TelemetryEnvelopeParser) — tópico sites/{site_id}/gateways/{gateway_id}/
telemetry e payload {gateway_id, cpu_pct, gpu_pct, fps, cameras_connected,
timestamp}. Regressão do achado em TESTE-E2E.md (achado 2): a versão
anterior publicava em gateways/{gateway_id}/health com nomes de campo
diferentes (reported_at, cpu_percent, ...), que o device-fleet-service não
conseguia interpretar.
"""
import json
from datetime import UTC, datetime
from typing import cast
from uuid import uuid4

import paho.mqtt.client as mqtt

from edge_agent.domain.health import CameraConnectionStatus, HealthStatus
from edge_agent.infrastructure.messaging.mqtt_health_reporter import MqttHealthReporter


class FakePublishResult:
    rc = 0


class FakeMqttClient:
    def __init__(self) -> None:
        self.published: list[tuple[str, str]] = []

    def publish(self, topic: str, payload: str, qos: int) -> FakePublishResult:
        self.published.append((topic, payload))
        return FakePublishResult()


def test_report_publishes_to_device_fleet_telemetry_topic() -> None:
    client = FakeMqttClient()
    site_id = uuid4()
    gateway_id = uuid4()
    reporter = MqttHealthReporter(cast(mqtt.Client, client), site_id=site_id)
    status = HealthStatus(
        gateway_id=gateway_id,
        reported_at=datetime(2026, 1, 1, 12, 0, 0, tzinfo=UTC),
        uptime_seconds=120.0,
        cpu_percent=42.5,
        gpu_percent=None,
        inference_fps=8.3,
        cameras=(CameraConnectionStatus(camera_id=uuid4(), connected=True, fps=8.3),),
    )

    reporter.report(status)

    assert len(client.published) == 1
    topic, payload = client.published[0]
    assert topic == f"sites/{site_id}/gateways/{gateway_id}/telemetry"

    body = json.loads(payload)
    assert body == {
        "gateway_id": str(gateway_id),
        "cpu_pct": 42.5,
        "gpu_pct": None,
        "fps": 8.3,
        "cameras_connected": 1,
        "timestamp": "2026-01-01T12:00:00Z",
    }


def test_report_counts_only_connected_cameras() -> None:
    client = FakeMqttClient()
    reporter = MqttHealthReporter(cast(mqtt.Client, client), site_id=uuid4())
    status = HealthStatus(
        gateway_id=uuid4(),
        reported_at=datetime.now(UTC),
        uptime_seconds=1.0,
        cpu_percent=1.0,
        gpu_percent=None,
        inference_fps=1.0,
        cameras=(
            CameraConnectionStatus(camera_id=uuid4(), connected=True, fps=1.0),
            CameraConnectionStatus(camera_id=uuid4(), connected=False, fps=0.0),
        ),
    )

    reporter.report(status)

    body = json.loads(client.published[0][1])
    assert body["cameras_connected"] == 1
