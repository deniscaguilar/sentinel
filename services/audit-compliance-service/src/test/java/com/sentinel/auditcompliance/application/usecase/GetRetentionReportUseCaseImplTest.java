package com.sentinel.auditcompliance.application.usecase;

import com.sentinel.auditcompliance.application.port.in.RetentionReportItem;
import com.sentinel.auditcompliance.application.port.out.RetentionInventory;
import com.sentinel.auditcompliance.application.port.out.RetentionPolicyRepositoryPort;
import com.sentinel.auditcompliance.application.port.out.RetentionRunRepositoryPort;
import com.sentinel.auditcompliance.application.port.out.RetentionTargetPort;
import com.sentinel.auditcompliance.domain.model.RetentionPolicy;
import com.sentinel.auditcompliance.domain.model.RetentionRun;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Cobre RF04 sem contexto Spring — mocka os ports, como definido em architecture-patterns.md. */
class GetRetentionReportUseCaseImplTest {

    @Test
    void relatorioCombinaInventarioDoAlvoComAUltimaExecucaoDoJob() {
        RetentionPolicyRepositoryPort policyRepository = mock(RetentionPolicyRepositoryPort.class);
        RetentionRunRepositoryPort runRepository = mock(RetentionRunRepositoryPort.class);
        RetentionTargetPort mediaTarget = mock(RetentionTargetPort.class);

        when(policyRepository.findAll()).thenReturn(List.of(new RetentionPolicy("media", 90)));
        Instant oldest = Instant.parse("2026-05-01T00:00:00Z");
        when(mediaTarget.inspect()).thenReturn(new RetentionInventory(42L, oldest));
        when(runRepository.findLatestByResourceType("media"))
                .thenReturn(Optional.of(RetentionRun.of(UUID.randomUUID(), Instant.parse("2026-08-01T00:00:00Z"), "media", 5)));

        var useCase = new GetRetentionReportUseCaseImpl(policyRepository, runRepository, Map.of("media", mediaTarget));

        List<RetentionReportItem> report = useCase.generateReport();

        assertThat(report).hasSize(1);
        RetentionReportItem item = report.get(0);
        assertThat(item.resourceType()).isEqualTo("media");
        assertThat(item.retentionDays()).isEqualTo(90);
        assertThat(item.targetAvailable()).isTrue();
        assertThat(item.activeCount()).isEqualTo(42L);
        assertThat(item.oldestOccurredAt()).isEqualTo(oldest);
        assertThat(item.nextPurgeAt()).isEqualTo(oldest.plus(90, java.time.temporal.ChronoUnit.DAYS));
        assertThat(item.lastRunAt()).isEqualTo(Instant.parse("2026-08-01T00:00:00Z"));
        assertThat(item.lastRunRecordsPurged()).isEqualTo(5);
    }

    @Test
    void politicaSemAlvoRegistradoApareceComoIndisponivelENaoQuebra() {
        RetentionPolicyRepositoryPort policyRepository = mock(RetentionPolicyRepositoryPort.class);
        RetentionRunRepositoryPort runRepository = mock(RetentionRunRepositoryPort.class);

        when(policyRepository.findAll()).thenReturn(List.of(new RetentionPolicy("raw_event", 30)));
        when(runRepository.findLatestByResourceType("raw_event")).thenReturn(Optional.empty());

        var useCase = new GetRetentionReportUseCaseImpl(policyRepository, runRepository, Map.of());

        List<RetentionReportItem> report = useCase.generateReport();

        assertThat(report).hasSize(1);
        RetentionReportItem item = report.get(0);
        assertThat(item.targetAvailable()).isFalse();
        assertThat(item.activeCount()).isZero();
        assertThat(item.oldestOccurredAt()).isNull();
        assertThat(item.nextPurgeAt()).isNull();
        assertThat(item.lastRunAt()).isNull();
        assertThat(item.lastRunRecordsPurged()).isNull();
    }
}
