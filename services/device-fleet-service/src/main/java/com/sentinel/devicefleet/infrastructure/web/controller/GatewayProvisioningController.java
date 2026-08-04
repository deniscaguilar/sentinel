package com.sentinel.devicefleet.infrastructure.web.controller;

import com.sentinel.devicefleet.application.port.in.RegisterGatewayUseCase;
import com.sentinel.devicefleet.infrastructure.web.dto.GatewayProvisionResponse;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** RF01: registro de gateways (já cadastrados no camera-management-service) na AWS IoT Device Management. */
@RestController
@RequestMapping("/api/v1/fleet/gateways")
public class GatewayProvisioningController {

    private final RegisterGatewayUseCase registerGatewayUseCase;

    public GatewayProvisioningController(RegisterGatewayUseCase registerGatewayUseCase) {
        this.registerGatewayUseCase = registerGatewayUseCase;
    }

    @PostMapping("/{gatewayId}/provision")
    public GatewayProvisionResponse provision(@PathVariable UUID gatewayId) {
        return GatewayProvisionResponse.from(registerGatewayUseCase.registerGateway(gatewayId));
    }
}
