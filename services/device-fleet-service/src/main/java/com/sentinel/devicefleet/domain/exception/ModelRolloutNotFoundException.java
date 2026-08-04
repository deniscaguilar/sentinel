package com.sentinel.devicefleet.domain.exception;

import java.util.UUID;

public class ModelRolloutNotFoundException extends RuntimeException {

    public ModelRolloutNotFoundException(UUID rolloutId) {
        super("Rollout de modelo não encontrado: " + rolloutId);
    }
}
