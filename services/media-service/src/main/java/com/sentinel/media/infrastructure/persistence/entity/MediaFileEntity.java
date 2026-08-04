package com.sentinel.media.infrastructure.persistence.entity;

import com.sentinel.media.domain.model.MediaStorageClass;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "media_files", schema = "media")
public class MediaFileEntity {

    @Id
    private UUID id;

    @Column(name = "event_id", nullable = false, unique = true)
    private UUID eventId;

    @Column(name = "s3_key", nullable = false)
    private String s3Key;

    @Column(name = "content_type", nullable = false)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Enumerated(EnumType.STRING)
    @Column(name = "storage_class", nullable = false)
    private MediaStorageClass storageClass;

    @Column(name = "uploaded_at", nullable = false)
    private Instant uploadedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    protected MediaFileEntity() {
    }

    public MediaFileEntity(
            UUID id,
            UUID eventId,
            String s3Key,
            String contentType,
            long sizeBytes,
            MediaStorageClass storageClass,
            Instant uploadedAt,
            Instant expiresAt) {
        this.id = id;
        this.eventId = eventId;
        this.s3Key = s3Key;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.storageClass = storageClass;
        this.uploadedAt = uploadedAt;
        this.expiresAt = expiresAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getEventId() {
        return eventId;
    }

    public String getS3Key() {
        return s3Key;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public MediaStorageClass getStorageClass() {
        return storageClass;
    }

    public Instant getUploadedAt() {
        return uploadedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
