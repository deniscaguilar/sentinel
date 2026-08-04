package com.sentinel.alerting.infrastructure.persistence.entity;

import com.sentinel.alerting.domain.model.NotificationChannel;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "notification_rules", schema = "alerting")
public class NotificationRuleEntity {

    @Id
    private UUID id;

    @Column(name = "site_id", nullable = false)
    private UUID siteId;

    @Column(name = "incident_type", nullable = false)
    private String incidentType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationChannel channel;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false, columnDefinition = "text[]")
    private String[] recipients;

    protected NotificationRuleEntity() {
    }

    public NotificationRuleEntity(UUID id, UUID siteId, String incidentType, NotificationChannel channel, String[] recipients) {
        this.id = id;
        this.siteId = siteId;
        this.incidentType = incidentType;
        this.channel = channel;
        this.recipients = recipients;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSiteId() {
        return siteId;
    }

    public String getIncidentType() {
        return incidentType;
    }

    public NotificationChannel getChannel() {
        return channel;
    }

    public String[] getRecipients() {
        return recipients;
    }
}
