"""Caso de uso central: recebe um frame, roda detecção, decide se vira evento
e publica. Depende apenas dos ports (application.ports) e de domain, nunca de
uma implementação concreta — sem import de OpenCV, YOLOX ou paho-mqtt aqui.

Uma instância é dedicada a uma única câmera (o `ObjectTracker` interno mantém
identidade de objetos entre frames e não pode ser compartilhado entre
câmeras) — a composição em `main.py` cria um `ProcessFrameUseCase` por
câmera configurada.
"""
from __future__ import annotations

from typing import TYPE_CHECKING
from uuid import UUID, uuid4

from edge_agent.application.ports.detector import ObjectDetector
from edge_agent.application.ports.event_publisher import EventPublisher
from edge_agent.domain.detection import DetectionEvent, EventType, Frame, RawDetection
from edge_agent.domain.geometry import distance
from edge_agent.domain.object_classes import ABANDONABLE_OBJECT_CLASSES, CELL_PHONE, PERSON
from edge_agent.domain.tracking import AbandonedObjectSignal, LoiteringSignal, ObjectTracker
from edge_agent.domain.zone import Zone

if TYPE_CHECKING:
    from edge_agent.application.ports.clip_recorder import ClipRecorder
    from edge_agent.application.ports.media_upload_queue import MediaUploadQueue

# Distância máxima (coordenadas normalizadas 0-1) entre o centro de uma
# detecção de dispositivo e o centro de uma pessoa para considerar "uso
# indevido de dispositivo móvel" (RF02) — a pessoa que aparenta segurar o
# aparelho, não apenas estar na cena.
_DEVICE_PROXIMITY_THRESHOLD = 0.15

# Eventos que justificam gravar um clipe de evidência (RF04). person.count é
# telemetria de fluxo, não um incidente — não gera clipe. Decisão registrada
# em specs/progress.md (log de decisões).
_CLIP_WORTHY_EVENT_TYPES = frozenset(
    {
        EventType.OBJECT_ABANDONED,
        EventType.PERSON_LOITERING,
        EventType.DEVICE_USAGE_DETECTED,
    }
)

_DEFAULT_LOITERING_THRESHOLD_SECONDS = 300.0
_DEFAULT_ABANDONED_THRESHOLD_SECONDS = 180.0


class ProcessFrameUseCase:
    def __init__(
        self,
        detector: ObjectDetector,
        publisher: EventPublisher,
        *,
        site_id: UUID,
        gateway_id: UUID,
        zones: tuple[Zone, ...] = (),
        trackable_object_classes: frozenset[str] = ABANDONABLE_OBJECT_CLASSES,
        device_classes: frozenset[str] = frozenset({CELL_PHONE}),
        loitering_threshold_seconds: float = _DEFAULT_LOITERING_THRESHOLD_SECONDS,
        abandoned_threshold_seconds: float = _DEFAULT_ABANDONED_THRESHOLD_SECONDS,
        clip_recorder: ClipRecorder | None = None,
        media_queue: MediaUploadQueue | None = None,
    ) -> None:
        self._detector = detector
        self._publisher = publisher
        self._site_id = site_id
        self._gateway_id = gateway_id
        self._zones = zones
        self._device_classes = device_classes
        self._clip_recorder = clip_recorder
        self._media_queue = media_queue
        self._tracker = ObjectTracker(
            zones=zones,
            loitering_threshold_seconds=loitering_threshold_seconds,
            abandoned_threshold_seconds=abandoned_threshold_seconds,
            trackable_object_classes=frozenset({PERSON}) | trackable_object_classes,
        )

    def execute(self, frame: Frame) -> list[DetectionEvent]:
        """Roda a inferência sobre o frame e publica os eventos resultantes."""
        raw_detections = self._detector.detect(frame)

        events: list[DetectionEvent] = []
        events.extend(self._person_count_events(frame, raw_detections))
        events.extend(self._device_usage_events(frame, raw_detections))

        signals = self._tracker.update(raw_detections, frame.captured_at)
        events.extend(self._signal_events(frame, signals))

        for event in events:
            self._publisher.publish(event)
            self._capture_media_if_warranted(frame, event)
        return events

    def _person_count_events(
        self, frame: Frame, detections: list[RawDetection]
    ) -> list[DetectionEvent]:
        persons = [d for d in detections if d.object_class == PERSON]
        if not persons:
            return []
        if not self._zones:
            return [
                self._build_event(
                    frame,
                    EventType.PERSON_COUNT,
                    {"count": len(persons), "zone_id": None},
                    confidence=_average_confidence(persons),
                )
            ]
        events: list[DetectionEvent] = []
        for zone in self._zones:
            in_zone = [p for p in persons if zone.contains(*p.bbox.centroid())]
            if not in_zone:
                continue
            events.append(
                self._build_event(
                    frame,
                    EventType.PERSON_COUNT,
                    {"count": len(in_zone), "zone_id": zone.zone_id},
                    confidence=_average_confidence(in_zone),
                )
            )
        return events

    def _device_usage_events(
        self, frame: Frame, detections: list[RawDetection]
    ) -> list[DetectionEvent]:
        persons = [d for d in detections if d.object_class == PERSON]
        devices = [d for d in detections if d.object_class in self._device_classes]
        events: list[DetectionEvent] = []
        for device in devices:
            holder = self._closest_person(device, persons)
            if holder is None:
                continue
            events.append(
                self._build_event(
                    frame,
                    EventType.DEVICE_USAGE_DETECTED,
                    {
                        "device_class": device.object_class,
                        "person_bbox": [
                            holder.bbox.x,
                            holder.bbox.y,
                            holder.bbox.width,
                            holder.bbox.height,
                        ],
                    },
                    confidence=device.confidence,
                )
            )
        return events

    def _closest_person(
        self, device: RawDetection, persons: list[RawDetection]
    ) -> RawDetection | None:
        device_center = device.bbox.centroid()
        closest: RawDetection | None = None
        closest_distance = _DEVICE_PROXIMITY_THRESHOLD
        for person in persons:
            person_distance = distance(person.bbox.centroid(), device_center)
            if person_distance <= closest_distance:
                closest_distance = person_distance
                closest = person
        return closest

    def _signal_events(
        self, frame: Frame, signals: list[LoiteringSignal | AbandonedObjectSignal]
    ) -> list[DetectionEvent]:
        events: list[DetectionEvent] = []
        for signal in signals:
            if isinstance(signal, LoiteringSignal):
                events.append(
                    self._build_event(
                        frame,
                        EventType.PERSON_LOITERING,
                        {
                            "zone_id": signal.zone_id,
                            "duration_seconds": signal.duration_seconds,
                        },
                        confidence=1.0,
                    )
                )
            else:
                events.append(
                    self._build_event(
                        frame,
                        EventType.OBJECT_ABANDONED,
                        {
                            "object_class": signal.object_class,
                            "location_x": signal.location_x,
                            "location_y": signal.location_y,
                            "stationary_seconds": signal.stationary_seconds,
                        },
                        confidence=1.0,
                    )
                )
        return events

    def _build_event(
        self,
        frame: Frame,
        event_type: EventType,
        metadata: dict[str, object],
        confidence: float,
    ) -> DetectionEvent:
        return DetectionEvent(
            schema_version="1.0",
            event_id=uuid4(),
            event_type=event_type,
            site_id=self._site_id,
            camera_id=frame.camera_id,
            gateway_id=self._gateway_id,
            detected_at=frame.captured_at,
            confidence=confidence,
            metadata=metadata,
        )

    def _capture_media_if_warranted(self, frame: Frame, event: DetectionEvent) -> None:
        if self._clip_recorder is None or self._media_queue is None:
            return
        if event.event_type not in _CLIP_WORTHY_EVENT_TYPES:
            return
        file_path = self._clip_recorder.record_clip(event.event_id, frame)
        self._media_queue.enqueue(event.event_id, file_path)


def _average_confidence(detections: list[RawDetection]) -> float:
    return sum(d.confidence for d in detections) / len(detections)
