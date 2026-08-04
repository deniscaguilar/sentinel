package com.sentinel.cameramanagement.domain.exception;

import java.util.UUID;

public class GatewayNotFoundException extends RuntimeException {

    public GatewayNotFoundException(UUID gatewayId) {
        super("Gateway não encontrado: " + gatewayId);
    }
}
