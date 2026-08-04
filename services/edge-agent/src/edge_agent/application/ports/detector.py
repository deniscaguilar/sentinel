"""Port de inferência — implementado por infrastructure.inference (YOLOX)."""
from typing import Protocol

from edge_agent.domain.detection import Frame, RawDetection


class ObjectDetector(Protocol):
    def detect(self, frame: Frame) -> list[RawDetection]: ...
