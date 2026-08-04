package com.sentinel.eventingestion.infrastructure.persistence.entity;

import com.sentinel.eventingestion.domain.model.EventType;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "raw_events", schema = "event_ingestion")
public class RawEventEntity {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private EventType eventType;

    @Column(name = "site_id", nullable = false)
    private UUID siteId;

    @Column(name = "camera_id", nullable = false)
    private UUID cameraId;

    @Column(name = "gateway_id", nullable = false)
    private UUID gatewayId;

    @Column(name = "detected_at", nullable = false)
    private Instant detectedAt;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(nullable = false)
    private double confidence;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private String metadata;

    @Column(name = "media_ref")
    private String mediaRef;

    @Column(name = "schema_version", nullable = false)
    private String schemaVersion;

    protected RawEventEntity() {
    }

    public RawEventEntity(
            UUID id,
            EventType eventType,
            UUID siteId,
            UUID cameraId,
            UUID gatewayId,
            Instant detectedAt,
            Instant receivedAt,
            double confidence,
            String metadata,
            String mediaRef,
            String schemaVersion) {
        this.id = id;
        this.eventType = eventType;
        this.siteId = siteId;
        this.cameraId = cameraId;
        this.gatewayId = gatewayId;
        this.detectedAt = detectedAt;
        this.receivedAt = receivedAt;
        this.confidence = confidence;
        this.metadata = metadata;
        this.mediaRef = mediaRef;
        this.schemaVersion = schemaVersion;
    }

    public UUID getId() {
        return id;
    }

    public EventType getEventType() {
        return eventType;
    }

    public UUID getSiteId() {
        return siteId;
    }

    public UUID getCameraId() {
        return cameraId;
    }

    public UUID getGatewayId() {
        return gatewayId;
    }

    public Instant getDetectedAt() {
        return detectedAt;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public double getConfidence() {
        return confidence;
    }

    public String getMetadata() {
        return metadata;
    }

    public String getMediaRef() {
        return mediaRef;
    }

    public String getSchemaVersion() {
        return schemaVersion;
    }
}
