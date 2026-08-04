package com.sentinel.devicefleet.application.port.in;

import java.util.UUID;

/** RF01: registra um gateway (já cadastrado no camera-management-service) na AWS IoT Device Management. */
public interface RegisterGatewayUseCase {

    GatewayProvisioning registerGateway(UUID gatewayId);
}
