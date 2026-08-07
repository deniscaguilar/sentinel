package com.sentinel.devicefleet.infrastructure.web.controller;

import com.sentinel.devicefleet.application.port.in.GetFleetStatusUseCase;
import com.sentinel.devicefleet.application.port.in.GetGatewayTelemetryUseCase;
import com.sentinel.devicefleet.infrastructure.web.dto.FleetStatusResponse;
import com.sentinel.devicefleet.infrastructure.web.dto.GatewayTelemetryResponse;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** RF03: status agregado da frota e telemetria de um gateway específico. */
@RestController
@RequestMapping("/api/v1/fleet")
public class FleetController {

    private final GetFleetStatusUseCase getFleetStatusUseCase;
    private final GetGatewayTelemetryUseCase getGatewayTelemetryUseCase;

    public FleetController(
            GetFleetStatusUseCase getFleetStatusUseCase, GetGatewayTelemetryUseCase getGatewayTelemetryUseCase) {
        this.getFleetStatusUseCase = getFleetStatusUseCase;
        this.getGatewayTelemetryUseCase = getGatewayTelemetryUseCase;
    }

    /** {@code site_id} ausente agrega todos os sites — o dashboard sempre passa o site selecionado. */
    @GetMapping("/status")
    public FleetStatusResponse status(@RequestParam(name = "site_id", required = false) UUID siteId) {
        return FleetStatusResponse.from(getFleetStatusUseCase.getFleetStatus(siteId));
    }

    @GetMapping("/gateways/{gatewayId}/telemetry")
    public GatewayTelemetryResponse telemetry(@PathVariable UUID gatewayId) {
        return GatewayTelemetryResponse.from(getGatewayTelemetryUseCase.getTelemetry(gatewayId));
    }
}
