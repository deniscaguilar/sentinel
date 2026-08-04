package com.sentinel.devicefleet.domain.model;

import java.util.List;

/** RF04: status agregado do rollout, derivado do status de cada {@link RolloutTarget}. */
public enum RolloutStatus {
    PENDING,
    COMPLETED,
    FAILED;

    public static RolloutStatus computeFrom(List<RolloutTarget> targets) {
        if (targets.isEmpty() || targets.stream().anyMatch(t -> !t.isTerminal())) {
            return PENDING;
        }
        boolean anyFailed = targets.stream().anyMatch(t -> t.status() == RolloutTargetStatus.FAILED);
        return anyFailed ? FAILED : COMPLETED;
    }
}
