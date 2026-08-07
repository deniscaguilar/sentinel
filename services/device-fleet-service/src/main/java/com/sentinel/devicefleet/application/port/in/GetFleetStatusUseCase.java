package com.sentinel.devicefleet.application.port.in;

import java.util.UUID;

/** RF03: status agregado da frota, opcionalmente restrito a um site (siteId == null: todos os sites). */
public interface GetFleetStatusUseCase {

    FleetStatus getFleetStatus(UUID siteId);
}
