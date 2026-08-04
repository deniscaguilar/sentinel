package com.sentinel.cameramanagement.application.port.in;

import com.sentinel.cameramanagement.domain.model.Gateway;

import java.util.UUID;

public interface GetGatewayUseCase {

    Gateway getGateway(UUID gatewayId);
}
