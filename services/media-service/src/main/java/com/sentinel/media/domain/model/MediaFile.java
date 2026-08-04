package com.sentinel.media.domain.model;

import java.time.Instant;
import java.util.UUID;

public record MediaFile(
        UUID id,
        UUID eventId,
        String s3Key,
        String contentType,
        long sizeBytes,
        MediaStorageClass storageClass,
        Instant uploadedAt,
        Instant expiresAt) {

    private static final String KEY_PREFIX = "media/";

    /** RF01: chave determinística por evento — um único arquivo de mídia por {@code event_id}. */
    public static String s3KeyForEvent(UUID eventId) {
        return KEY_PREFIX + eventId;
    }

    public MediaFile withStorageClass(MediaStorageClass newStorageClass) {
        return new MediaFile(id, eventId, s3Key, contentType, sizeBytes, newStorageClass, uploadedAt, expiresAt);
    }
}
