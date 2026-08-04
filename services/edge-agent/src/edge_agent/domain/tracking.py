"""Rastreamento de objetos entre frames — deriva sinais que dependem do
tempo (permanência em zona restrita, objeto parado por tempo suficiente para
ser considerado abandonado). Puro: só dataclasses, aritmética e datetime.

Um `ObjectTracker` é dedicado a uma única câmera — câmeras diferentes não
compartilham estado (`ProcessFrameUseCase` mantém um tracker por câmera).
"""
from __future__ import annotations

from dataclasses import dataclass
from datetime import datetime

from edge_agent.domain.detection import BoundingBox, RawDetection
from edge_agent.domain.geometry import distance
from edge_agent.domain.object_classes import PERSON
from edge_agent.domain.zone import Zone

# Distância máxima (em coordenadas normalizadas 0-1) entre centroides para
# considerar que uma detecção nova pertence a um track já existente.
_MATCH_DISTANCE_THRESHOLD = 0.08
# Abaixo desse deslocamento entre frames, o objeto é considerado "parado".
_STATIONARY_DISTANCE_THRESHOLD = 0.03
# Track sem detecção correspondente por mais tempo que isso é descartado.
_TRACK_TIMEOUT_SECONDS = 5.0


@dataclass(frozen=True)
class LoiteringSignal:
    zone_id: str
    duration_seconds: float


@dataclass(frozen=True)
class AbandonedObjectSignal:
    object_class: str
    location_x: float
    location_y: float
    stationary_seconds: float


@dataclass
class _Track:
    object_class: str
    bbox: BoundingBox
    last_seen: datetime
    stationary_since: datetime
    current_zone_id: str | None
    zone_entered_at: datetime | None
    loitering_reported: bool = False
    abandoned_reported: bool = False


class ObjectTracker:
    """Casa detecções brutas entre frames sucessivos (nearest-centroid, por
    classe) e deriva `LoiteringSignal`/`AbandonedObjectSignal` quando o tempo
    de permanência em zona ou de imobilidade ultrapassa o limiar configurado.
    """

    def __init__(
        self,
        zones: tuple[Zone, ...],
        loitering_threshold_seconds: float,
        abandoned_threshold_seconds: float,
        trackable_object_classes: frozenset[str],
    ) -> None:
        self._zones = zones
        self._loitering_threshold_seconds = loitering_threshold_seconds
        self._abandoned_threshold_seconds = abandoned_threshold_seconds
        self._trackable_object_classes = trackable_object_classes
        self._tracks: dict[int, _Track] = {}
        self._next_track_id = 0

    def update(
        self, detections: list[RawDetection], timestamp: datetime
    ) -> list[LoiteringSignal | AbandonedObjectSignal]:
        self._match_and_update(detections, timestamp)
        self._drop_stale_tracks(timestamp)
        return self._derive_signals(timestamp)

    def _match_and_update(self, detections: list[RawDetection], timestamp: datetime) -> None:
        unmatched_track_ids = set(self._tracks.keys())
        for detection in detections:
            if detection.object_class not in self._trackable_object_classes:
                continue
            centroid = detection.bbox.centroid()
            matched_id = self._find_closest_track(
                detection.object_class, centroid, unmatched_track_ids
            )
            if matched_id is not None:
                unmatched_track_ids.discard(matched_id)
                self._update_track(matched_id, detection, centroid, timestamp)
            else:
                self._create_track(detection, timestamp)

    def _find_closest_track(
        self,
        object_class: str,
        centroid: tuple[float, float],
        candidate_ids: set[int],
    ) -> int | None:
        best_id: int | None = None
        best_distance = _MATCH_DISTANCE_THRESHOLD
        for track_id in candidate_ids:
            track = self._tracks[track_id]
            if track.object_class != object_class:
                continue
            candidate_distance = distance(track.bbox.centroid(), centroid)
            if candidate_distance <= best_distance:
                best_distance = candidate_distance
                best_id = track_id
        return best_id

    def _create_track(self, detection: RawDetection, timestamp: datetime) -> None:
        track_id = self._next_track_id
        self._next_track_id += 1
        zone_id = self._zone_containing(detection.bbox)
        self._tracks[track_id] = _Track(
            object_class=detection.object_class,
            bbox=detection.bbox,
            last_seen=timestamp,
            stationary_since=timestamp,
            current_zone_id=zone_id,
            zone_entered_at=timestamp if zone_id is not None else None,
        )

    def _update_track(
        self,
        track_id: int,
        detection: RawDetection,
        centroid: tuple[float, float],
        timestamp: datetime,
    ) -> None:
        track = self._tracks[track_id]
        moved = distance(track.bbox.centroid(), centroid) > _STATIONARY_DISTANCE_THRESHOLD
        zone_id = self._zone_containing(detection.bbox)
        if zone_id != track.current_zone_id:
            track.current_zone_id = zone_id
            track.zone_entered_at = timestamp if zone_id is not None else None
            track.loitering_reported = False
        track.bbox = detection.bbox
        track.last_seen = timestamp
        if moved:
            track.stationary_since = timestamp
            track.abandoned_reported = False

    def _zone_containing(self, bbox: BoundingBox) -> str | None:
        x, y = bbox.centroid()
        for zone in self._zones:
            if zone.contains(x, y):
                return zone.zone_id
        return None

    def _drop_stale_tracks(self, timestamp: datetime) -> None:
        stale_ids = [
            track_id
            for track_id, track in self._tracks.items()
            if (timestamp - track.last_seen).total_seconds() > _TRACK_TIMEOUT_SECONDS
        ]
        for track_id in stale_ids:
            del self._tracks[track_id]

    def _derive_signals(
        self, timestamp: datetime
    ) -> list[LoiteringSignal | AbandonedObjectSignal]:
        signals: list[LoiteringSignal | AbandonedObjectSignal] = []
        for track in self._tracks.values():
            signals.extend(self._loitering_signal(track, timestamp))
            signals.extend(self._abandoned_signal(track, timestamp))
        return signals

    def _loitering_signal(self, track: _Track, timestamp: datetime) -> list[LoiteringSignal]:
        if track.object_class != PERSON or track.current_zone_id is None:
            return []
        if track.loitering_reported or track.zone_entered_at is None:
            return []
        duration = (timestamp - track.zone_entered_at).total_seconds()
        if duration < self._loitering_threshold_seconds:
            return []
        track.loitering_reported = True
        return [LoiteringSignal(zone_id=track.current_zone_id, duration_seconds=duration)]

    def _abandoned_signal(
        self, track: _Track, timestamp: datetime
    ) -> list[AbandonedObjectSignal]:
        if track.object_class == PERSON or track.abandoned_reported:
            return []
        duration = (timestamp - track.stationary_since).total_seconds()
        if duration < self._abandoned_threshold_seconds:
            return []
        track.abandoned_reported = True
        x, y = track.bbox.centroid()
        return [
            AbandonedObjectSignal(
                object_class=track.object_class,
                location_x=x,
                location_y=y,
                stationary_seconds=duration,
            )
        ]
