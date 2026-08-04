package com.sentinel.devicefleet.infrastructure.web.dto;

import com.sentinel.devicefleet.domain.model.RolloutTarget;

import java.time.Instant;
import java.util.UUID;

public record RolloutTargetResponse(
        UUID gatewayId, String status, Instant sentAt, Instant confirmedAt, String failureReason) {

    public static RolloutTargetResponse from(RolloutTarget target) {
        return new RolloutTargetResponse(
                target.gatewayId(), target.status().name(), target.sentAt(), target.confirmedAt(), target.failureReason());
    }
}
