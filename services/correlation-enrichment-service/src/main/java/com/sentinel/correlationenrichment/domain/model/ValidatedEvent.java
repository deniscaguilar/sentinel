package com.sentinel.correlationenrichment.domain.model;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Evento validado consumido da fila publicada pelo event-ingestion-service
 * (RF01), já no formato do envelope padrão (specs/00-overview.md).
 * {@code metadata} chega parseado (não como string JSON opaca, diferente de
 * {@code RawEvent} no event-ingestion-service) porque RF04 precisa inspecionar
 * campos específicos dela (ex.: {@code stationary_seconds}) para decidir
 * elegibilidade de alerta.
 */
public record ValidatedEvent(
        UUID eventId,
        EventType eventType,
        UUID siteId,
        UUID cameraId,
        Instant detectedAt,
        Map<String, Object> metadata) {
}
