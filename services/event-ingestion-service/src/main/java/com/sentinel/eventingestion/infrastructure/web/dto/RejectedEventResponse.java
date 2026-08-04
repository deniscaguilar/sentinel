package com.sentinel.eventingestion.infrastructure.web.dto;

import com.sentinel.eventingestion.domain.model.RejectedEvent;

import java.time.Instant;
import java.util.UUID;

public record RejectedEventResponse(UUID id, String payload, String reason, Instant receivedAt) {

    public static RejectedEventResponse from(RejectedEvent rejectedEvent) {
        return new RejectedEventResponse(
                rejectedEvent.id(), rejectedEvent.payload(), rejectedEvent.reason(), rejectedEvent.receivedAt());
    }
}
