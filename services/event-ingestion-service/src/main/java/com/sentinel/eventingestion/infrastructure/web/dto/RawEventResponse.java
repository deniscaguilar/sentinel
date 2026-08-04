package com.sentinel.eventingestion.infrastructure.web.dto;

import com.sentinel.eventingestion.domain.model.RawEvent;

import java.time.Instant;
import java.util.UUID;

/** {@code metadata} é retornado como string com o JSON serializado (mesmo padrão de "zones" no camera-management-service). */
public record RawEventResponse(
        UUID id,
        String eventType,
        UUID siteId,
        UUID cameraId,
        UUID gatewayId,
        Instant detectedAt,
        Instant receivedAt,
        double confidence,
        String metadata,
        String mediaRef,
        String schemaVersion) {

    public static RawEventResponse from(RawEvent event) {
        return new RawEventResponse(
                event.id(),
                event.eventType().wireValue(),
                event.siteId(),
                event.cameraId(),
                event.gatewayId(),
                event.detectedAt(),
                event.receivedAt(),
                event.confidence(),
                event.metadata(),
                event.mediaRef(),
                event.schemaVersion());
    }
}
