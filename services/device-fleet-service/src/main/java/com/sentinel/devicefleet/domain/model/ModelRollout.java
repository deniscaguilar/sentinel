package com.sentinel.devicefleet.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** RF04: atualização de versão do modelo YOLOX disparada para um ou mais gateways. */
public record ModelRollout(
        UUID id,
        String targetModelVersion,
        List<RolloutTarget> targets,
        RolloutStatus status,
        Instant createdAt) {

    public static ModelRollout create(UUID id, String targetModelVersion, List<RolloutTarget> targets, Instant createdAt) {
        return new ModelRollout(id, targetModelVersion, targets, RolloutStatus.computeFrom(targets), createdAt);
    }

    public ModelRollout withTargets(List<RolloutTarget> updatedTargets) {
        return new ModelRollout(id, targetModelVersion, updatedTargets, RolloutStatus.computeFrom(updatedTargets), createdAt);
    }
}
