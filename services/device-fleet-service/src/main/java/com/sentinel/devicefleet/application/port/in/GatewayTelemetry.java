package com.sentinel.devicefleet.application.port.in;

import com.sentinel.devicefleet.domain.model.Gateway;
import com.sentinel.devicefleet.domain.model.HeartbeatSample;

import java.util.List;

/** RF03: snapshot atual do gateway + histórico recente de telemetria. */
public record GatewayTelemetry(Gateway gateway, List<HeartbeatSample> recentHeartbeats) {
}
