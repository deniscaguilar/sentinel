package com.sentinel.media.application.usecase;

import com.sentinel.media.application.port.in.ApplyRetentionPolicyUseCase.RetentionResult;
import com.sentinel.media.application.port.out.MediaFileRepositoryPort;
import com.sentinel.media.application.port.out.MediaStoragePort;
import com.sentinel.media.domain.model.MediaFile;
import com.sentinel.media.domain.model.MediaStorageClass;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** RF04 — política de retenção: transição de classe de armazenamento e exclusão por expiração. */
@ExtendWith(MockitoExtension.class)
class ApplyRetentionPolicyUseCaseImplTest {

    @Mock
    private MediaFileRepositoryPort repository;

    @Mock
    private MediaStoragePort storagePort;

    private final Clock clock = Clock.fixed(Instant.parse("2026-08-03T10:00:00Z"), ZoneOffset.UTC);
    private static final Duration TRANSITION_AFTER = Duration.ofDays(30);

    @Test
    void moveArquivosStandardEnviadosHaMaisDeNDiasParaArmazenamentoArquival() {
        MediaFile eligible = new MediaFile(
                UUID.randomUUID(), UUID.randomUUID(), "media/a", "image/jpeg", 100L,
                MediaStorageClass.STANDARD, clock.instant().minus(31, java.time.temporal.ChronoUnit.DAYS),
                clock.instant().plusSeconds(3600));
        when(repository.findByStorageClassAndUploadedAtBefore(eq(MediaStorageClass.STANDARD), any()))
                .thenReturn(List.of(eligible));
        when(repository.findByExpiresAtBefore(any())).thenReturn(List.of());
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        RetentionResult result = new ApplyRetentionPolicyUseCaseImpl(repository, storagePort, TRANSITION_AFTER, clock)
                .applyRetentionPolicy();

        assertThat(result.transitionedToArchival()).isEqualTo(1);
        assertThat(result.deleted()).isEqualTo(0);
        verify(storagePort).transitionToArchivalStorage(eligible.s3Key());
        ArgumentCaptor<MediaFile> captor = ArgumentCaptor.forClass(MediaFile.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().storageClass()).isEqualTo(MediaStorageClass.GLACIER_INSTANT_RETRIEVAL);
    }

    @Test
    void excluiArquivosComExpiresAtVencidoDoS3EDoRegistro() {
        MediaFile expired = new MediaFile(
                UUID.randomUUID(), UUID.randomUUID(), "media/b", "image/jpeg", 100L,
                MediaStorageClass.GLACIER_INSTANT_RETRIEVAL, clock.instant().minus(91, java.time.temporal.ChronoUnit.DAYS),
                clock.instant().minusSeconds(1));
        when(repository.findByStorageClassAndUploadedAtBefore(any(), any())).thenReturn(List.of());
        when(repository.findByExpiresAtBefore(any())).thenReturn(List.of(expired));

        RetentionResult result = new ApplyRetentionPolicyUseCaseImpl(repository, storagePort, TRANSITION_AFTER, clock)
                .applyRetentionPolicy();

        assertThat(result.deleted()).isEqualTo(1);
        assertThat(result.transitionedToArchival()).isEqualTo(0);
        verify(storagePort).delete(expired.s3Key());
        verify(repository).deleteByEventId(expired.eventId());
        verify(storagePort, never()).transitionToArchivalStorage(any());
    }

    @Test
    void naoFazNadaQuandoNaoHaArquivosElegiveis() {
        when(repository.findByStorageClassAndUploadedAtBefore(any(), any())).thenReturn(List.of());
        when(repository.findByExpiresAtBefore(any())).thenReturn(List.of());

        RetentionResult result = new ApplyRetentionPolicyUseCaseImpl(repository, storagePort, TRANSITION_AFTER, clock)
                .applyRetentionPolicy();

        assertThat(result.transitionedToArchival()).isEqualTo(0);
        assertThat(result.deleted()).isEqualTo(0);
        verify(storagePort, times(0)).delete(any());
        verify(storagePort, times(0)).transitionToArchivalStorage(any());
    }
}
