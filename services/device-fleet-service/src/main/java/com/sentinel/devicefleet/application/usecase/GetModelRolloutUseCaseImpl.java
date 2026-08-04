package com.sentinel.devicefleet.application.usecase;

import com.sentinel.devicefleet.application.port.in.GetModelRolloutUseCase;
import com.sentinel.devicefleet.application.port.out.ModelRolloutRepositoryPort;
import com.sentinel.devicefleet.domain.exception.ModelRolloutNotFoundException;
import com.sentinel.devicefleet.domain.model.ModelRollout;

import java.util.UUID;

public class GetModelRolloutUseCaseImpl implements GetModelRolloutUseCase {

    private final ModelRolloutRepositoryPort rolloutRepository;

    public GetModelRolloutUseCaseImpl(ModelRolloutRepositoryPort rolloutRepository) {
        this.rolloutRepository = rolloutRepository;
    }

    @Override
    public ModelRollout getRollout(UUID rolloutId) {
        return rolloutRepository.findById(rolloutId).orElseThrow(() -> new ModelRolloutNotFoundException(rolloutId));
    }
}
