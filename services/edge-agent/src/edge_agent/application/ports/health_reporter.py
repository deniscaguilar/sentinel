"""Port de telemetria de saúde (RF08) — implementado por
infrastructure.messaging.
"""
from typing import Protocol

from edge_agent.domain.health import HealthStatus


class HealthReporter(Protocol):
    def report(self, status: HealthStatus) -> None: ...
