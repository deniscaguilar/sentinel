"""Telemetria de saúde do gateway (RF08). Puro — sem psutil, sem MQTT aqui."""
from __future__ import annotations

from dataclasses import dataclass
from datetime import datetime
from uuid import UUID


@dataclass(frozen=True)
class CameraConnectionStatus:
    camera_id: UUID
    connected: bool
    fps: float


@dataclass(frozen=True)
class HealthStatus:
    gateway_id: UUID
    reported_at: datetime
    uptime_seconds: float
    cpu_percent: float
    gpu_percent: float | None
    inference_fps: float
    cameras: tuple[CameraConnectionStatus, ...]
