package com.sentinel.cameramanagement.infrastructure.web.dto;

import com.sentinel.cameramanagement.domain.model.Site;
import com.sentinel.cameramanagement.domain.model.SiteStatus;

import java.time.Instant;
import java.util.UUID;

public record SiteResponse(UUID id, String name, String address, SiteStatus status, Instant createdAt) {

    public static SiteResponse from(Site site) {
        return new SiteResponse(site.id(), site.name(), site.address(), site.status(), site.createdAt());
    }
}
