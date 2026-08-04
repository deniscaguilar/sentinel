package com.sentinel.media.infrastructure.web.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record UploadUrlRequest(@NotNull UUID eventId) {
}
