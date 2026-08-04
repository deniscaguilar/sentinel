package com.sentinel.alerting.infrastructure.web.dto;

import com.sentinel.alerting.domain.model.Alert;

import java.time.Instant;
import java.util.UUID;

public record AlertResponse(
        UUID id,
        UUID incidentId,
        UUID siteId,
        String channel,
        String recipient,
        String status,
        Instant sentAt,
        Instant acknowledgedAt,
        UUID acknowledgedBy) {

    public static AlertResponse from(Alert alert) {
        return new AlertResponse(
                alert.id(),
                alert.incidentId(),
                alert.siteId(),
                alert.channel().wireValue(),
                alert.recipient(),
                alert.status().name(),
                alert.sentAt(),
                alert.acknowledgedAt(),
                alert.acknowledgedBy());
    }
}
