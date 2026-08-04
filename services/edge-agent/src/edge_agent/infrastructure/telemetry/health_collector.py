"""Coleta métricas de saúde do gateway (RF08). CPU via psutil; GPU via sysfs
do Jetson/Tegra (`/sys/devices/gpu.0/load`, valor em permille conforme
documentação da NVIDIA) — retorna `None` fora desse hardware (ex.: rodando
em ambiente de desenvolvimento) em vez de falhar, já que RNF01 é específico
sobre o hardware alvo (Jetson Orin Nano) mas o agente precisa continuar
funcionando (com métrica de GPU ausente) em qualquer outro ambiente.
"""
from __future__ import annotations

import time
from datetime import UTC, datetime
from pathlib import Path
from uuid import UUID

import psutil

from edge_agent.domain.health import CameraConnectionStatus, HealthStatus

_JETSON_GPU_LOAD_PATH = Path("/sys/devices/gpu.0/load")
_PERMILLE_TO_PERCENT = 10.0


class HealthMetricsCollector:
    def __init__(self, gateway_id: UUID) -> None:
        self._gateway_id = gateway_id
        self._start_time = time.monotonic()

    def collect(
        self, inference_fps: float, cameras: tuple[CameraConnectionStatus, ...]
    ) -> HealthStatus:
        return HealthStatus(
            gateway_id=self._gateway_id,
            reported_at=datetime.now(UTC),
            uptime_seconds=time.monotonic() - self._start_time,
            cpu_percent=psutil.cpu_percent(),
            gpu_percent=_read_jetson_gpu_load(),
            inference_fps=inference_fps,
            cameras=cameras,
        )


def _read_jetson_gpu_load() -> float | None:
    if not _JETSON_GPU_LOAD_PATH.exists():
        return None
    try:
        raw = _JETSON_GPU_LOAD_PATH.read_text().strip()
        return int(raw) / _PERMILLE_TO_PERCENT
    except (OSError, ValueError):
        return None
