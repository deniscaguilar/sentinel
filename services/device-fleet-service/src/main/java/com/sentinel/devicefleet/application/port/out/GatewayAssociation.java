package com.sentinel.devicefleet.application.port.out;

import java.util.UUID;

/** RF01: resultado da validação do gateway (e seu site associado) no camera-management-service. */
public record GatewayAssociation(boolean found, UUID siteId) {

    public static GatewayAssociation notFound() {
        return new GatewayAssociation(false, null);
    }

    public static GatewayAssociation of(UUID siteId) {
        return new GatewayAssociation(true, siteId);
    }
}
