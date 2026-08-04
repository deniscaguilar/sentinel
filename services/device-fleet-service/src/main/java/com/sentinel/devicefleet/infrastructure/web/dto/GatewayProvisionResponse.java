package com.sentinel.devicefleet.infrastructure.web.dto;

import com.sentinel.devicefleet.application.port.in.GatewayProvisioning;

import java.util.UUID;

public record GatewayProvisionResponse(
        UUID gatewayId,
        String iotThingName,
        String certificateArn,
        String certificatePem,
        String privateKeyPem,
        String iotEndpoint,
        boolean alreadyProvisioned) {

    public static GatewayProvisionResponse from(GatewayProvisioning provisioning) {
        return new GatewayProvisionResponse(
                provisioning.gatewayId(), provisioning.iotThingName(), provisioning.certificateArn(),
                provisioning.certificatePem(), provisioning.privateKeyPem(), provisioning.iotEndpoint(),
                provisioning.alreadyProvisioned());
    }
}
