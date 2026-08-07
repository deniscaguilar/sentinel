package com.sentinel.cameramanagement.domain.model;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record Gateway(
        UUID id,
        UUID siteId,
        String modelVersion,
        Instant lastSeenAt,
        Set<UUID> cameraIds,
        UUID tenantId) {
}
