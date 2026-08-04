package com.sentinel.devicefleet.application.port.in;

import com.sentinel.devicefleet.domain.model.ModelRollout;

import java.util.UUID;

public interface GetModelRolloutUseCase {

    ModelRollout getRollout(UUID rolloutId);
}
