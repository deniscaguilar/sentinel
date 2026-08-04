package com.sentinel.devicefleet.infrastructure.web.dto;

import com.sentinel.devicefleet.domain.model.ModelRollout;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ModelRolloutResponse(
        UUID id, String targetModelVersion, String status, Instant createdAt, List<RolloutTargetResponse> targets) {

    public static ModelRolloutResponse from(ModelRollout rollout) {
        return new ModelRolloutResponse(
                rollout.id(), rollout.targetModelVersion(), rollout.status().name(), rollout.createdAt(),
                rollout.targets().stream().map(RolloutTargetResponse::from).toList());
    }
}
