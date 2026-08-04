package com.sentinel.cameramanagement.application.usecase;

import com.sentinel.cameramanagement.application.port.in.ListGatewaysUseCase;
import com.sentinel.cameramanagement.application.port.in.PagedResult;
import com.sentinel.cameramanagement.application.port.out.GatewayRepositoryPort;
import com.sentinel.cameramanagement.domain.model.Gateway;

public class ListGatewaysUseCaseImpl implements ListGatewaysUseCase {

    private final GatewayRepositoryPort gatewayRepository;

    public ListGatewaysUseCaseImpl(GatewayRepositoryPort gatewayRepository) {
        this.gatewayRepository = gatewayRepository;
    }

    @Override
    public PagedResult<Gateway> listGateways(int page, int size) {
        return new PagedResult<>(gatewayRepository.findAll(page, size), page, size, gatewayRepository.count());
    }
}
