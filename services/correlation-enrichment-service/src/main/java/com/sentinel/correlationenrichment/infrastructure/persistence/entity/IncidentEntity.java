package com.sentinel.correlationenrichment.infrastructure.persistence.entity;

import com.sentinel.correlationenrichment.domain.model.EventType;
import com.sentinel.correlationenrichment.domain.model.IncidentStatus;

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
@Table(name = "incidents", schema = "correlation")
public class IncidentEntity {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "incident_type", nullable = false)
    private EventType incidentType;

    @Column(name = "site_id", nullable = false)
    private UUID siteId;

    @Column(name = "camera_id", nullable = false)
    private UUID cameraId;

    @Column(name = "first_event_at", nullable = false)
    private Instant firstEventAt;

    @Column(name = "last_event_at", nullable = false)
    private Instant lastEventAt;

    @Column(name = "event_count", nullable = false)
    private int eventCount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private IncidentStatus status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private String metadata;

    @Column(name = "alerted_at")
    private Instant alertedAt;

    protected IncidentEntity() {
    }

    public IncidentEntity(
            UUID id,
            EventType incidentType,
            UUID siteId,
            UUID cameraId,
            Instant firstEventAt,
            Instant lastEventAt,
            int eventCount,
            IncidentStatus status,
            String metadata,
            Instant alertedAt) {
        this.id = id;
        this.incidentType = incidentType;
        this.siteId = siteId;
        this.cameraId = cameraId;
        this.firstEventAt = firstEventAt;
        this.lastEventAt = lastEventAt;
        this.eventCount = eventCount;
        this.status = status;
        this.metadata = metadata;
        this.alertedAt = alertedAt;
    }

    public UUID getId() {
        return id;
    }

    public EventType getIncidentType() {
        return incidentType;
    }

    public UUID getSiteId() {
        return siteId;
    }

    public UUID getCameraId() {
        return cameraId;
    }

    public Instant getFirstEventAt() {
        return firstEventAt;
    }

    public Instant getLastEventAt() {
        return lastEventAt;
    }

    public int getEventCount() {
        return eventCount;
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public String getMetadata() {
        return metadata;
    }

    public Instant getAlertedAt() {
        return alertedAt;
    }
}
