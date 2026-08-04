package com.sentinel.cameramanagement.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateSiteRequest(
        @NotBlank String name,
        String address) {
}
