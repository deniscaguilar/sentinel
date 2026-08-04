package com.sentinel.auditcompliance.application.usecase;

import com.sentinel.auditcompliance.application.port.in.ApplyRetentionPolicyUseCase;
import com.sentinel.auditcompliance.application.port.out.AuditLogRepositoryPort;
import com.sentinel.auditcompliance.application.port.out.RetentionPolicyRepositoryPort;
import com.sentinel.auditcompliance.application.port.out.RetentionRunRepositoryPort;
import com.sentinel.auditcompliance.application.port.out.RetentionTargetPort;
import com.sentinel.auditcompliance.application.port.out.RetentionTargetUnavailableException;
import com.sentinel.auditcompliance.domain.model.AuditLogEntry;
import com.sentinel.auditcompliance.domain.model.RetentionPolicy;
import com.sentinel.auditcompliance.domain.model.RetentionRun;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * RF03: aplica a política de retenção configurada, acionando cada
 * {@link RetentionTargetPort} registrado. RNF02: cada execução (por
 * {@code resourceType}) gera um {@link RetentionRun} e um
 * {@link AuditLogEntry} próprios ({@code action=retention.purge_executed}) —
 * o próprio job fica na trilha de auditoria que ele ajuda a manter. Uma
 * política sem alvo registrado, ou um alvo indisponível, é pulada com log —
 * não interrompe a aplicação da política nos demais tipos de recurso.
 */
public class ApplyRetentionPolicyUseCaseImpl implements ApplyRetentionPolicyUseCase {

    private static final Logger log = LoggerFactory.getLogger(ApplyRetentionPolicyUseCaseImpl.class);
    private static final String PURGE_ACTION = "retention.purge_executed";

    private final RetentionPolicyRepositoryPort retentionPolicyRepository;
    private final RetentionRunRepositoryPort retentionRunRepository;
    private final AuditLogRepositoryPort auditLogRepository;
    private final Map<String, RetentionTargetPort> targetsByResourceType;
    private final Clock clock;

    public ApplyRetentionPolicyUseCaseImpl(
            RetentionPolicyRepositoryPort retentionPolicyRepository,
            RetentionRunRepositoryPort retentionRunRepository,
            AuditLogRepositoryPort auditLogRepository,
            Map<String, RetentionTargetPort> targetsByResourceType,
            Clock clock) {
        this.retentionPolicyRepository = retentionPolicyRepository;
        this.retentionRunRepository = retentionRunRepository;
        this.auditLogRepository = auditLogRepository;
        this.targetsByResourceType = targetsByResourceType;
        this.clock = clock;
    }

    @Override
    public List<RetentionRunResult> apply() {
        List<RetentionRunResult> results = new ArrayList<>();
        for (RetentionPolicy policy : retentionPolicyRepository.findAll()) {
            applyPolicy(policy).ifPresent(results::add);
        }
        return results;
    }

    private Optional<RetentionRunResult> applyPolicy(RetentionPolicy policy) {
        RetentionTargetPort target = targetsByResourceType.get(policy.resourceType());
        if (target == null) {
            log.warn("Política de retenção configurada para '{}' sem alvo registrado — pulando.",
                    policy.resourceType());
            return Optional.empty();
        }

        Instant cutoff = clock.instant().minus(policy.retentionDays(), ChronoUnit.DAYS);
        int purged;
        try {
            purged = target.purgeOlderThan(cutoff);
        } catch (RetentionTargetUnavailableException e) {
            log.error("Falha ao aplicar retenção para '{}' — alvo indisponível.", policy.resourceType(), e);
            return Optional.empty();
        }

        Instant now = clock.instant();
        retentionRunRepository.save(RetentionRun.of(UUID.randomUUID(), now, policy.resourceType(), purged));
        auditLogRepository.save(AuditLogEntry.newEntry(
                null, PURGE_ACTION, policy.resourceType(), null, purgeDetailsJson(policy, cutoff, purged), now));

        return Optional.of(new RetentionRunResult(policy.resourceType(), purged));
    }

    private static String purgeDetailsJson(RetentionPolicy policy, Instant cutoff, int purged) {
        return "{\"retentionDays\":%d,\"cutoff\":\"%s\",\"recordsPurged\":%d}"
                .formatted(policy.retentionDays(), cutoff, purged);
    }
}
