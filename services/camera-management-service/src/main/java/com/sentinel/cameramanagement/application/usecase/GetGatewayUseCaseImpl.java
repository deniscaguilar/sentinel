package com.sentinel.cameramanagement.application.usecase;

import com.sentinel.cameramanagement.application.port.in.GetGatewayUseCase;
import com.sentinel.cameramanagement.application.port.out.GatewayRepositoryPort;
import com.sentinel.cameramanagement.domain.exception.GatewayNotFoundException;
import com.sentinel.cameramanagement.domain.model.Gateway;

import java.util.UUID;

public class GetGatewayUseCaseImpl implements GetGatewayUseCase {

    private final GatewayRepositoryPort gatewayRepository;

    public GetGatewayUseCaseImpl(GatewayRepositoryPort gatewayRepository) {
        this.gatewayRepository = gatewayRepository;
    }

    @Override
    public Gateway getGateway(UUID gatewayId) {
        return gatewayRepository.findById(gatewayId).orElseThrow(() -> new GatewayNotFoundException(gatewayId));
    }
}
