package com.sentinel.cameramanagement.infrastructure.web.dto;

import com.sentinel.cameramanagement.domain.model.Gateway;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record GatewayResponse(
        UUID id,
        UUID siteId,
        String modelVersion,
        Instant lastSeenAt,
        Set<UUID> cameraIds,
        UUID tenantId) {

    public static GatewayResponse from(Gateway gateway) {
        return new GatewayResponse(
                gateway.id(), gateway.siteId(), gateway.modelVersion(), gateway.lastSeenAt(), gateway.cameraIds(),
                gateway.tenantId());
    }
}
