package com.sentinel.devicefleet.domain.model;

import java.time.Instant;
import java.util.UUID;

/** RF04/RNF02: estado de aplicação do rollout em um gateway específico. */
public record RolloutTarget(
        UUID id,
        UUID rolloutId,
        UUID gatewayId,
        RolloutTargetStatus status,
        Instant sentAt,
        Instant confirmedAt,
        String failureReason) {

    public static RolloutTarget pending(UUID id, UUID rolloutId, UUID gatewayId) {
        return new RolloutTarget(id, rolloutId, gatewayId, RolloutTargetStatus.PENDING, null, null, null);
    }

    public RolloutTarget markSent(Instant sentAt) {
        return new RolloutTarget(id, rolloutId, gatewayId, RolloutTargetStatus.SENT, sentAt, null, null);
    }

    public RolloutTarget markPublishFailed(String reason, Instant when) {
        return new RolloutTarget(id, rolloutId, gatewayId, RolloutTargetStatus.FAILED, null, when, reason);
    }

    public RolloutTarget markApplied(Instant confirmedAt) {
        return new RolloutTarget(id, rolloutId, gatewayId, RolloutTargetStatus.APPLIED, sentAt, confirmedAt, null);
    }

    public RolloutTarget markFailed(String reason, Instant confirmedAt) {
        return new RolloutTarget(id, rolloutId, gatewayId, RolloutTargetStatus.FAILED, sentAt, confirmedAt, reason);
    }

    public boolean isTerminal() {
        return status == RolloutTargetStatus.APPLIED || status == RolloutTargetStatus.FAILED;
    }
}
