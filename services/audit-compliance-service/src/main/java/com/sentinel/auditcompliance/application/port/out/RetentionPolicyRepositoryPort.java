package com.sentinel.auditcompliance.application.port.out;

import com.sentinel.auditcompliance.domain.model.RetentionPolicy;

import java.util.List;

public interface RetentionPolicyRepositoryPort {

    List<RetentionPolicy> findAll();

    RetentionPolicy save(RetentionPolicy policy);
}
