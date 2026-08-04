"""Caso de uso de telemetria de saúde (RF08) — só orquestra, a coleta de
métricas de CPU/GPU/FPS é responsabilidade de infrastructure.
"""
from __future__ import annotations

from edge_agent.application.ports.health_reporter import HealthReporter
from edge_agent.domain.health import HealthStatus


class ReportHealthUseCase:
    def __init__(self, reporter: HealthReporter) -> None:
        self._reporter = reporter

    def execute(self, status: HealthStatus) -> None:
        self._reporter.report(status)
