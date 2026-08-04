package com.sentinel.auditcompliance.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "retention_policies", schema = "audit")
public class RetentionPolicyEntity {

    @Id
    @Column(name = "resource_type")
    private String resourceType;

    @Column(name = "retention_days", nullable = false)
    private int retentionDays;

    protected RetentionPolicyEntity() {
    }

    public RetentionPolicyEntity(String resourceType, int retentionDays) {
        this.resourceType = resourceType;
        this.retentionDays = retentionDays;
    }

    public String getResourceType() {
        return resourceType;
    }

    public int getRetentionDays() {
        return retentionDays;
    }

    public void setRetentionDays(int retentionDays) {
        this.retentionDays = retentionDays;
    }
}
