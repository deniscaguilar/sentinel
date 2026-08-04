package com.sentinel.auditcompliance.application.port.out;

import com.sentinel.auditcompliance.domain.model.RetentionRun;

import java.util.Optional;

public interface RetentionRunRepositoryPort {

    RetentionRun save(RetentionRun run);

    Optional<RetentionRun> findLatestByResourceType(String resourceType);
}
