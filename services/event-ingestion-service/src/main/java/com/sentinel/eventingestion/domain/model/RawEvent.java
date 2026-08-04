package com.sentinel.eventingestion.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Evento validado (envelope + câmera), pronto para persistência (RF04). O
 * {@code id} é o próprio {@code event_id} gerado pelo edge-agent — reutilizado
 * como chave primária de {@code raw_events}.
 */
public record RawEvent(
        UUID id,
        EventType eventType,
        UUID siteId,
        UUID cameraId,
        UUID gatewayId,
        Instant detectedAt,
        Instant receivedAt,
        double confidence,
        String metadata,
        String mediaRef,
        String schemaVersion) {
}
