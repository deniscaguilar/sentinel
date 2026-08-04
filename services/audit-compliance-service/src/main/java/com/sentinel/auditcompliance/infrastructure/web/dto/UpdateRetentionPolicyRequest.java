package com.sentinel.auditcompliance.infrastructure.web.dto;

import jakarta.validation.constraints.Positive;

public record UpdateRetentionPolicyRequest(@Positive int retentionDays) {
}
