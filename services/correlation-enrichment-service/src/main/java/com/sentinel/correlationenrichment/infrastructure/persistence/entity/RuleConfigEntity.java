package com.sentinel.correlationenrichment.infrastructure.persistence.entity;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "rule_configs", schema = "correlation")
public class RuleConfigEntity {

    @Id
    @Column(name = "event_type")
    private String eventType;

    @Column(name = "dedup_window_seconds", nullable = false)
    private int dedupWindowSeconds;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "alert_threshold", nullable = false, columnDefinition = "jsonb")
    private String alertThreshold;

    protected RuleConfigEntity() {
    }

    public RuleConfigEntity(String eventType, int dedupWindowSeconds, String alertThreshold) {
        this.eventType = eventType;
        this.dedupWindowSeconds = dedupWindowSeconds;
        this.alertThreshold = alertThreshold;
    }

    public String getEventType() {
        return eventType;
    }

    public int getDedupWindowSeconds() {
        return dedupWindowSeconds;
    }

    public String getAlertThreshold() {
        return alertThreshold;
    }
}
