package com.sentinel.media.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record ConfirmUploadRequest(
        @NotNull UUID eventId,
        @NotBlank String s3Key,
        @Positive long sizeBytes,
        @NotBlank String contentType) {
}
