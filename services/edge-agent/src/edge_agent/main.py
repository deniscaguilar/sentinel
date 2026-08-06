"""Composição e loop principal do edge-agent (RF01-RF08) — wiring de todos
os adapters concretos em torno dos casos de uso e ports, conforme
specs/architecture-patterns.md.

Execução real neste hardware (câmera RTSP, broker MQTT/IoT Core, GPU
Jetson) não foi validada nesta sessão — sem acesso a esse hardware/rede.
Este módulo compõe as peças e roda um ciclo contínuo de
captura -> inferência -> publicação por câmera configurada; ver
specs/progress.md para o que ainda precisa de validação manual em campo.
"""
from __future__ import annotations

import logging
import time
from uuid import UUID

from edge_agent.application.use_cases.drain_pending_uploads import DrainPendingUploadsUseCase
from edge_agent.application.use_cases.process_frame import ProcessFrameUseCase
from edge_agent.application.use_cases.report_health import ReportHealthUseCase
from edge_agent.domain.health import CameraConnectionStatus
from edge_agent.infrastructure.auth.refreshing_token_provider import RefreshingTokenProvider
from edge_agent.infrastructure.capture.rtsp_frame_source import RtspFrameSource
from edge_agent.infrastructure.config.loader import load_config
from edge_agent.infrastructure.config.mapper import to_domain_zones
from edge_agent.infrastructure.inference.yolox_detector import YoloxOnnxDetector
from edge_agent.infrastructure.messaging import mqtt_client
from edge_agent.infrastructure.messaging.mqtt_event_publisher import MqttEventPublisher
from edge_agent.infrastructure.messaging.mqtt_health_reporter import MqttHealthReporter
from edge_agent.infrastructure.messaging.resilient_event_publisher import ResilientEventPublisher
from edge_agent.infrastructure.queue.local_event_queue import LocalEventQueue
from edge_agent.infrastructure.queue.local_media_upload_queue import LocalMediaUploadQueue
from edge_agent.infrastructure.storage.s3_media_uploader import S3MediaUploader
from edge_agent.infrastructure.storage.snapshot_clip_recorder import SnapshotClipRecorder
from edge_agent.infrastructure.telemetry.health_collector import HealthMetricsCollector

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

_HEALTH_REPORT_INTERVAL_SECONDS = 60.0
_DRAIN_INTERVAL_SECONDS = 30.0
_ALL_CAMERAS_DISCONNECTED_BACKOFF_SECONDS = 1.0


def run() -> None:
    config = load_config()

    client = mqtt_client.connect(
        broker=config.mqtt.broker,
        port=config.mqtt.port,
        cert_path=config.mqtt.cert_path,
        key_path=config.mqtt.key_path,
        ca_path=config.mqtt.ca_path,
        client_id=str(config.gateway_id),
    )
    event_queue = LocalEventQueue(config.storage.event_queue_path)
    publisher = ResilientEventPublisher(MqttEventPublisher(client), event_queue)

    report_health = ReportHealthUseCase(MqttHealthReporter(client, site_id=config.site_id))
    health_collector = HealthMetricsCollector(config.gateway_id)

    clip_recorder = SnapshotClipRecorder(config.storage.clip_output_dir)
    upload_queue = LocalMediaUploadQueue(config.storage.upload_queue_path)
    token_provider = RefreshingTokenProvider(
        auth_service_url=config.media_service.auth_service_url,
        initial_refresh_token=config.media_service.auth_refresh_token,
        token_path=config.storage.auth_refresh_token_path,
    )
    media_uploader = S3MediaUploader(config.media_service.url, token_provider)
    drain_uploads = DrainPendingUploadsUseCase(upload_queue, media_uploader)

    detector = YoloxOnnxDetector(
        config.model_path,
        confidence_threshold=config.thresholds.detection_confidence,
        nms_threshold=config.thresholds.nms,
        providers=config.model_providers,
    )

    frame_sources = {
        camera.camera_id: RtspFrameSource(camera.camera_id, camera.rtsp_url)
        for camera in config.cameras
    }
    process_frame_use_cases = {
        camera.camera_id: ProcessFrameUseCase(
            detector,
            publisher,
            site_id=config.site_id,
            gateway_id=config.gateway_id,
            zones=to_domain_zones(camera.zones),
            loitering_threshold_seconds=config.thresholds.loitering_seconds,
            abandoned_threshold_seconds=config.thresholds.abandoned_object_seconds,
            clip_recorder=clip_recorder,
            media_queue=upload_queue,
        )
        for camera in config.cameras
    }
    frame_counts: dict[UUID, int] = dict.fromkeys(frame_sources, 0)

    logger.info(
        "edge-agent iniciado: gateway=%s, %d câmera(s)", config.gateway_id, len(config.cameras)
    )

    last_health_report = time.monotonic()
    last_drain = time.monotonic()
    while True:
        any_connected = False
        for camera_id, frame_source in frame_sources.items():
            frame = frame_source.read_frame()
            if frame is None:
                continue
            any_connected = True
            process_frame_use_cases[camera_id].execute(frame)
            frame_counts[camera_id] += 1
        if not any_connected:
            time.sleep(_ALL_CAMERAS_DISCONNECTED_BACKOFF_SECONDS)

        now = time.monotonic()
        if now - last_drain >= _DRAIN_INTERVAL_SECONDS:
            publisher.drain_pending()
            drain_uploads.execute()
            last_drain = now

        if now - last_health_report >= _HEALTH_REPORT_INTERVAL_SECONDS:
            elapsed = now - last_health_report
            cameras_status = tuple(
                CameraConnectionStatus(
                    camera_id=camera_id,
                    connected=source.is_connected(),
                    fps=frame_counts[camera_id] / elapsed,
                )
                for camera_id, source in frame_sources.items()
            )
            report_health.execute(
                health_collector.collect(
                    inference_fps=sum(frame_counts.values()) / elapsed,
                    cameras=cameras_status,
                )
            )
            frame_counts = dict.fromkeys(frame_counts, 0)
            last_health_report = now


if __name__ == "__main__":
    run()
