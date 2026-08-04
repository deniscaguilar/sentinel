package com.sentinel.devicefleet.application.port.out;

import com.sentinel.devicefleet.domain.model.Gateway;

import java.time.Instant;

/** RF05: publica um alerta de gateway offline para o alerting-service. */
public interface FleetAlertPublisherPort {

    void publishGatewayOffline(Gateway gateway, Instant detectedAt);
}
