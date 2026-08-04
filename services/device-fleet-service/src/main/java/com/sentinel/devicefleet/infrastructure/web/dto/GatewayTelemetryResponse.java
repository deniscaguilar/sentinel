package com.sentinel.devicefleet.infrastructure.web.dto;

import com.sentinel.devicefleet.application.port.in.GatewayTelemetry;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record GatewayTelemetryResponse(
        UUID gatewayId,
        UUID siteId,
        String modelVersion,
        String status,
        Instant lastHeartbeatAt,
        List<HeartbeatResponse> recentHeartbeats) {

    public static GatewayTelemetryResponse from(GatewayTelemetry telemetry) {
        return new GatewayTelemetryResponse(
                telemetry.gateway().id(),
                telemetry.gateway().siteId(),
                telemetry.gateway().modelVersion(),
                telemetry.gateway().status().name(),
                telemetry.gateway().lastHeartbeatAt(),
                telemetry.recentHeartbeats().stream().map(HeartbeatResponse::from).toList());
    }
}
