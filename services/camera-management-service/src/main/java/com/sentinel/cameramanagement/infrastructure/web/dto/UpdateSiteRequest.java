package com.sentinel.cameramanagement.infrastructure.web.dto;

import com.sentinel.cameramanagement.domain.model.SiteStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpdateSiteRequest(
        @NotBlank String name,
        String address,
        @NotNull SiteStatus status) {
}
