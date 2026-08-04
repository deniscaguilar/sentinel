package com.sentinel.devicefleet.application.port.in;

/** RF03: status agregado da frota. */
public interface GetFleetStatusUseCase {

    FleetStatus getFleetStatus();
}
