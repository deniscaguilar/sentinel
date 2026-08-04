package com.sentinel.auditcompliance.infrastructure.web.dto;

import com.sentinel.auditcompliance.domain.model.RetentionPolicy;

public record RetentionPolicyResponse(String resourceType, int retentionDays) {

    public static RetentionPolicyResponse from(RetentionPolicy policy) {
        return new RetentionPolicyResponse(policy.resourceType(), policy.retentionDays());
    }
}
