package com.sentinel.auditcompliance.infrastructure.config;

import com.sentinel.auditcompliance.application.port.in.ApplyRetentionPolicyUseCase;
import com.sentinel.auditcompliance.application.port.in.GetRetentionReportUseCase;
import com.sentinel.auditcompliance.application.port.in.RecordAuditEventUseCase;
import com.sentinel.auditcompliance.application.port.in.SearchAuditLogUseCase;
import com.sentinel.auditcompliance.application.port.in.UpdateRetentionPolicyUseCase;
import com.sentinel.auditcompliance.application.port.out.AuditLogRepositoryPort;
import com.sentinel.auditcompliance.application.port.out.RetentionPolicyRepositoryPort;
import com.sentinel.auditcompliance.application.port.out.RetentionRunRepositoryPort;
import com.sentinel.auditcompliance.application.port.out.RetentionTargetPort;
import com.sentinel.auditcompliance.application.usecase.ApplyRetentionPolicyUseCaseImpl;
import com.sentinel.auditcompliance.application.usecase.GetRetentionReportUseCaseImpl;
import com.sentinel.auditcompliance.application.usecase.RecordAuditEventUseCaseImpl;
import com.sentinel.auditcompliance.application.usecase.SearchAuditLogUseCaseImpl;
import com.sentinel.auditcompliance.application.usecase.UpdateRetentionPolicyUseCaseImpl;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Único ponto do sistema que constrói os usecases (POJOs puros, sem anotações
 * Spring) e os conecta aos adapters de infraestrutura — mantém
 * application/usecase testável sem contexto Spring.
 */
@Configuration
public class UseCaseConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public RecordAuditEventUseCase recordAuditEventUseCase(AuditLogRepositoryPort auditLogRepository) {
        return new RecordAuditEventUseCaseImpl(auditLogRepository);
    }

    @Bean
    public SearchAuditLogUseCase searchAuditLogUseCase(AuditLogRepositoryPort auditLogRepository) {
        return new SearchAuditLogUseCaseImpl(auditLogRepository);
    }

    @Bean
    public UpdateRetentionPolicyUseCase updateRetentionPolicyUseCase(RetentionPolicyRepositoryPort retentionPolicyRepository) {
        return new UpdateRetentionPolicyUseCaseImpl(retentionPolicyRepository);
    }

    @Bean
    public GetRetentionReportUseCase getRetentionReportUseCase(
            RetentionPolicyRepositoryPort retentionPolicyRepository,
            RetentionRunRepositoryPort retentionRunRepository,
            List<RetentionTargetPort> retentionTargets) {
        return new GetRetentionReportUseCaseImpl(
                retentionPolicyRepository, retentionRunRepository, targetsByResourceType(retentionTargets));
    }

    @Bean
    public ApplyRetentionPolicyUseCase applyRetentionPolicyUseCase(
            RetentionPolicyRepositoryPort retentionPolicyRepository,
            RetentionRunRepositoryPort retentionRunRepository,
            AuditLogRepositoryPort auditLogRepository,
            List<RetentionTargetPort> retentionTargets,
            Clock clock) {
        return new ApplyRetentionPolicyUseCaseImpl(
                retentionPolicyRepository, retentionRunRepository, auditLogRepository,
                targetsByResourceType(retentionTargets), clock);
    }

    private static Map<String, RetentionTargetPort> targetsByResourceType(List<RetentionTargetPort> targets) {
        return targets.stream().collect(Collectors.toMap(RetentionTargetPort::resourceType, Function.identity()));
    }
}
