package com.sentinel.media.infrastructure.web.dto;

import com.sentinel.media.domain.model.MediaFile;
import com.sentinel.media.domain.model.MediaStorageClass;

import java.time.Instant;
import java.util.UUID;

public record MediaFileResponse(
        UUID eventId,
        String s3Key,
        String contentType,
        long sizeBytes,
        MediaStorageClass storageClass,
        Instant uploadedAt,
        Instant expiresAt) {

    public static MediaFileResponse from(MediaFile mediaFile) {
        return new MediaFileResponse(
                mediaFile.eventId(),
                mediaFile.s3Key(),
                mediaFile.contentType(),
                mediaFile.sizeBytes(),
                mediaFile.storageClass(),
                mediaFile.uploadedAt(),
                mediaFile.expiresAt());
    }
}
