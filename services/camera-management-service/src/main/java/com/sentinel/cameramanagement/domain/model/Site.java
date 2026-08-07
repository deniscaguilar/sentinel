package com.sentinel.cameramanagement.domain.model;

import java.time.Instant;
import java.util.UUID;

public record Site(UUID id, String name, String address, SiteStatus status, Instant createdAt, UUID tenantId) {
}
