package com.sentinel.alerting.infrastructure.persistence.entity;

import com.sentinel.alerting.domain.model.AlertStatus;
import com.sentinel.alerting.domain.model.NotificationChannel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "alerts", schema = "alerting")
public class AlertEntity {

    @Id
    private UUID id;

    @Column(name = "incident_id", nullable = false)
    private UUID incidentId;

    @Column(name = "site_id", nullable = false)
    private UUID siteId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationChannel channel;

    @Column(nullable = false)
    private String recipient;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlertStatus status;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "acknowledged_at")
    private Instant acknowledgedAt;

    @Column(name = "acknowledged_by")
    private UUID acknowledgedBy;

    protected AlertEntity() {
    }

    public AlertEntity(
            UUID id,
            UUID incidentId,
            UUID siteId,
            NotificationChannel channel,
            String recipient,
            AlertStatus status,
            Instant sentAt,
            Instant acknowledgedAt,
            UUID acknowledgedBy) {
        this.id = id;
        this.incidentId = incidentId;
        this.siteId = siteId;
        this.channel = channel;
        this.recipient = recipient;
        this.status = status;
        this.sentAt = sentAt;
        this.acknowledgedAt = acknowledgedAt;
        this.acknowledgedBy = acknowledgedBy;
    }

    public UUID getId() {
        return id;
    }

    public UUID getIncidentId() {
        return incidentId;
    }

    public UUID getSiteId() {
        return siteId;
    }

    public NotificationChannel getChannel() {
        return channel;
    }

    public String getRecipient() {
        return recipient;
    }

    public AlertStatus getStatus() {
        return status;
    }

    public Instant getSentAt() {
        return sentAt;
    }

    public Instant getAcknowledgedAt() {
        return acknowledgedAt;
    }

    public UUID getAcknowledgedBy() {
        return acknowledgedBy;
    }
}
