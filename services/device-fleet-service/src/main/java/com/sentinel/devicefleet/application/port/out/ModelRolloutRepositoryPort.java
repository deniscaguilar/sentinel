package com.sentinel.devicefleet.application.port.out;

import com.sentinel.devicefleet.domain.model.ModelRollout;

import java.util.Optional;
import java.util.UUID;

public interface ModelRolloutRepositoryPort {

    ModelRollout save(ModelRollout rollout);

    Optional<ModelRollout> findById(UUID rolloutId);
}
