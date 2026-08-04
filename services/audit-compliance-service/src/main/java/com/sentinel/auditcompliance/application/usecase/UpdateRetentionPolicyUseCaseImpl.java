package com.sentinel.auditcompliance.application.usecase;

import com.sentinel.auditcompliance.application.port.in.UpdateRetentionPolicyUseCase;
import com.sentinel.auditcompliance.application.port.out.RetentionPolicyRepositoryPort;
import com.sentinel.auditcompliance.domain.model.RetentionPolicy;

public class UpdateRetentionPolicyUseCaseImpl implements UpdateRetentionPolicyUseCase {

    private final RetentionPolicyRepositoryPort retentionPolicyRepository;

    public UpdateRetentionPolicyUseCaseImpl(RetentionPolicyRepositoryPort retentionPolicyRepository) {
        this.retentionPolicyRepository = retentionPolicyRepository;
    }

    @Override
    public RetentionPolicy updatePolicy(String resourceType, int retentionDays) {
        return retentionPolicyRepository.save(new RetentionPolicy(resourceType, retentionDays));
    }
}
