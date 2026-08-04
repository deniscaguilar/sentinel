"""Port de entrada de frames — implementado por infrastructure.capture."""
from typing import Protocol

from edge_agent.domain.detection import Frame


class FrameSource(Protocol):
    def read_frame(self) -> Frame | None: ...
