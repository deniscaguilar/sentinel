package com.sentinel.devicefleet.application.port.in;

import java.util.UUID;

/** RF03: telemetria (atual + histórico recente) de um gateway específico. */
public interface GetGatewayTelemetryUseCase {

    GatewayTelemetry getTelemetry(UUID gatewayId);
}
