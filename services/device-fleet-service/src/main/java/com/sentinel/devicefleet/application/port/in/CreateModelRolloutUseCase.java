package com.sentinel.devicefleet.application.port.in;

import com.sentinel.devicefleet.domain.model.ModelRollout;

import java.util.Set;
import java.util.UUID;

/** RF04: dispara a atualização de uma versão de modelo YOLOX para um ou mais gateways. */
public interface CreateModelRolloutUseCase {

    ModelRollout createRollout(String targetModelVersion, Set<UUID> gatewayIds);
}
