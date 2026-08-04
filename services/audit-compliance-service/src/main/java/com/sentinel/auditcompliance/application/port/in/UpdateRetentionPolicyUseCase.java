package com.sentinel.auditcompliance.application.port.in;

import com.sentinel.auditcompliance.domain.model.RetentionPolicy;

/** RF03: configura o prazo de retenção (em dias) de um tipo de recurso, sem redeploy. */
public interface UpdateRetentionPolicyUseCase {

    RetentionPolicy updatePolicy(String resourceType, int retentionDays);
}
