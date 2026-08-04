package com.sentinel.auditcompliance.application.usecase;

import com.sentinel.auditcompliance.application.port.in.GetRetentionReportUseCase;
import com.sentinel.auditcompliance.application.port.in.RetentionReportItem;
import com.sentinel.auditcompliance.application.port.out.RetentionInventory;
import com.sentinel.auditcompliance.application.port.out.RetentionPolicyRepositoryPort;
import com.sentinel.auditcompliance.application.port.out.RetentionRunRepositoryPort;
import com.sentinel.auditcompliance.application.port.out.RetentionTargetPort;
import com.sentinel.auditcompliance.domain.model.RetentionPolicy;
import com.sentinel.auditcompliance.domain.model.RetentionRun;

import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** RF04: relatório de retenção — o que existe, há quanto tempo, quando será excluído. */
public class GetRetentionReportUseCaseImpl implements GetRetentionReportUseCase {

    private final RetentionPolicyRepositoryPort retentionPolicyRepository;
    private final RetentionRunRepositoryPort retentionRunRepository;
    private final Map<String, RetentionTargetPort> targetsByResourceType;

    public GetRetentionReportUseCaseImpl(
            RetentionPolicyRepositoryPort retentionPolicyRepository,
            RetentionRunRepositoryPort retentionRunRepository,
            Map<String, RetentionTargetPort> targetsByResourceType) {
        this.retentionPolicyRepository = retentionPolicyRepository;
        this.retentionRunRepository = retentionRunRepository;
        this.targetsByResourceType = targetsByResourceType;
    }

    @Override
    public List<RetentionReportItem> generateReport() {
        return retentionPolicyRepository.findAll().stream().map(this::toReportItem).toList();
    }

    private RetentionReportItem toReportItem(RetentionPolicy policy) {
        RetentionTargetPort target = targetsByResourceType.get(policy.resourceType());
        RetentionInventory inventory = target != null ? target.inspect() : RetentionInventory.empty();
        Optional<RetentionRun> lastRun = retentionRunRepository.findLatestByResourceType(policy.resourceType());

        return new RetentionReportItem(
                policy.resourceType(),
                policy.retentionDays(),
                target != null,
                inventory.activeCount(),
                inventory.oldestOccurredAt(),
                nextPurgeAt(inventory, policy),
                lastRun.map(RetentionRun::executedAt).orElse(null),
                lastRun.map(RetentionRun::recordsPurged).orElse(null));
    }

    private static java.time.Instant nextPurgeAt(RetentionInventory inventory, RetentionPolicy policy) {
        if (inventory.oldestOccurredAt() == null) {
            return null;
        }
        return inventory.oldestOccurredAt().plus(policy.retentionDays(), ChronoUnit.DAYS);
    }
}
