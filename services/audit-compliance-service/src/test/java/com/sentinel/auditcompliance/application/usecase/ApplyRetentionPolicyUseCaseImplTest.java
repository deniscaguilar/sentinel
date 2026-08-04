package com.sentinel.auditcompliance.application.usecase;

import com.sentinel.auditcompliance.application.port.in.ApplyRetentionPolicyUseCase.RetentionRunResult;
import com.sentinel.auditcompliance.application.port.out.AuditLogRepositoryPort;
import com.sentinel.auditcompliance.application.port.out.RetentionPolicyRepositoryPort;
import com.sentinel.auditcompliance.application.port.out.RetentionRunRepositoryPort;
import com.sentinel.auditcompliance.application.port.out.RetentionTargetPort;
import com.sentinel.auditcompliance.application.port.out.RetentionTargetUnavailableException;
import com.sentinel.auditcompliance.domain.model.AuditLogEntry;
import com.sentinel.auditcompliance.domain.model.RetentionPolicy;
import com.sentinel.auditcompliance.domain.model.RetentionRun;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Cobre RF03/RNF02 sem contexto Spring — mocka os ports, como definido em architecture-patterns.md. */
class ApplyRetentionPolicyUseCaseImplTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-08-03T12:00:00Z"), ZoneOffset.UTC);

    private RetentionPolicyRepositoryPort policyRepository;
    private RetentionRunRepositoryPort runRepository;
    private AuditLogRepositoryPort auditLogRepository;
    private RetentionTargetPort mediaTarget;
    private ApplyRetentionPolicyUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        policyRepository = mock(RetentionPolicyRepositoryPort.class);
        runRepository = mock(RetentionRunRepositoryPort.class);
        auditLogRepository = mock(AuditLogRepositoryPort.class);
        mediaTarget = mock(RetentionTargetPort.class);
        when(mediaTarget.resourceType()).thenReturn("media");
        when(auditLogRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(runRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        useCase = new ApplyRetentionPolicyUseCaseImpl(
                policyRepository, runRepository, auditLogRepository, Map.of("media", mediaTarget), FIXED_CLOCK);
    }

    @Test
    void aplicaPoliticaAcionandoOAlvoComOCutoffCorretoEPersisteRunEAuditLog() {
        when(policyRepository.findAll()).thenReturn(List.of(new RetentionPolicy("media", 90)));
        when(mediaTarget.purgeOlderThan(any())).thenReturn(7);

        List<RetentionRunResult> results = useCase.apply();

        assertThat(results).containsExactly(new RetentionRunResult("media", 7));

        ArgumentCaptor<Instant> cutoffCaptor = ArgumentCaptor.forClass(Instant.class);
        verify(mediaTarget).purgeOlderThan(cutoffCaptor.capture());
        assertThat(cutoffCaptor.getValue()).isEqualTo(Instant.parse("2026-05-05T12:00:00Z"));

        ArgumentCaptor<RetentionRun> runCaptor = ArgumentCaptor.forClass(RetentionRun.class);
        verify(runRepository).save(runCaptor.capture());
        assertThat(runCaptor.getValue().resourceType()).isEqualTo("media");
        assertThat(runCaptor.getValue().recordsPurged()).isEqualTo(7);
        assertThat(runCaptor.getValue().executedAt()).isEqualTo(FIXED_CLOCK.instant());

        ArgumentCaptor<AuditLogEntry> entryCaptor = ArgumentCaptor.forClass(AuditLogEntry.class);
        verify(auditLogRepository).save(entryCaptor.capture());
        assertThat(entryCaptor.getValue().action()).isEqualTo("retention.purge_executed");
        assertThat(entryCaptor.getValue().resourceType()).isEqualTo("media");
        assertThat(entryCaptor.getValue().actorUserId()).isNull();
        assertThat(entryCaptor.getValue().details()).contains("\"recordsPurged\":7");
    }

    @Test
    void politicaSemAlvoRegistradoEhPuladaSemFalhar() {
        when(policyRepository.findAll()).thenReturn(List.of(new RetentionPolicy("raw_event", 90)));

        List<RetentionRunResult> results = useCase.apply();

        assertThat(results).isEmpty();
        verify(runRepository, never()).save(any());
        verify(auditLogRepository, never()).save(any());
    }

    @Test
    void alvoIndisponivelEhCapturadoENaoInterrompeAsDemaisPoliticas() {
        RetentionTargetPort rawEventTarget = mock(RetentionTargetPort.class);
        when(rawEventTarget.resourceType()).thenReturn("raw_event");
        useCase = new ApplyRetentionPolicyUseCaseImpl(
                policyRepository, runRepository, auditLogRepository,
                Map.of("media", mediaTarget, "raw_event", rawEventTarget), FIXED_CLOCK);

        when(policyRepository.findAll()).thenReturn(
                List.of(new RetentionPolicy("media", 90), new RetentionPolicy("raw_event", 30)));
        when(mediaTarget.purgeOlderThan(any()))
                .thenThrow(new RetentionTargetUnavailableException("indisponível", new RuntimeException()));
        when(rawEventTarget.purgeOlderThan(any())).thenReturn(3);

        List<RetentionRunResult> results = useCase.apply();

        assertThat(results).containsExactly(new RetentionRunResult("raw_event", 3));
        verify(runRepository, never()).save(argThatResourceType("media"));
        verify(runRepository).save(argThatResourceType("raw_event"));
    }

    private static RetentionRun argThatResourceType(String resourceType) {
        return org.mockito.ArgumentMatchers.argThat(run -> run != null && run.resourceType().equals(resourceType));
    }
}
