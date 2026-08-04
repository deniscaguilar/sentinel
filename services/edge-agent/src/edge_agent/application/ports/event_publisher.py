"""Port de publicação de eventos — implementado por infrastructure.messaging (MQTT)."""
from typing import Protocol

from edge_agent.domain.detection import DetectionEvent


class EventPublisher(Protocol):
    def publish(self, event: DetectionEvent) -> None: ...
