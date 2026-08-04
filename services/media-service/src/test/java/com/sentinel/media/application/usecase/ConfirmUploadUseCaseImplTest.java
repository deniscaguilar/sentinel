package com.sentinel.media.application.usecase;

import com.sentinel.media.application.port.out.MediaFileRepositoryPort;
import com.sentinel.media.domain.model.MediaFile;
import com.sentinel.media.domain.model.MediaStorageClass;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** RF02 — registra metadado do arquivo após upload confirmado. */
@ExtendWith(MockitoExtension.class)
class ConfirmUploadUseCaseImplTest {

    @Mock
    private MediaFileRepositoryPort repository;

    private final Clock clock = Clock.fixed(Instant.parse("2026-08-03T10:00:00Z"), ZoneOffset.UTC);
    private static final Duration DELETE_AFTER = Duration.ofDays(90);

    @Test
    void criaNovoRegistroComClasseStandardEExpiracaoCalculada() {
        when(repository.findByEventId(any())).thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        UUID eventId = UUID.randomUUID();

        MediaFile mediaFile = new ConfirmUploadUseCaseImpl(repository, DELETE_AFTER, clock)
                .confirmUpload(eventId, "media/" + eventId, 2048L, "image/jpeg");

        assertThat(mediaFile.eventId()).isEqualTo(eventId);
        assertThat(mediaFile.sizeBytes()).isEqualTo(2048L);
        assertThat(mediaFile.contentType()).isEqualTo("image/jpeg");
        assertThat(mediaFile.storageClass()).isEqualTo(MediaStorageClass.STANDARD);
        assertThat(mediaFile.uploadedAt()).isEqualTo(clock.instant());
        assertThat(mediaFile.expiresAt()).isEqualTo(clock.instant().plus(DELETE_AFTER));
    }

    @Test
    void confirmacaoRepetidaParaMesmoEventoReutilizaOMesmoId() {
        UUID eventId = UUID.randomUUID();
        UUID existingId = UUID.randomUUID();
        MediaFile existing = new MediaFile(
                existingId, eventId, "media/" + eventId, "image/jpeg", 100L,
                MediaStorageClass.STANDARD, clock.instant().minusSeconds(60), clock.instant().plusSeconds(60));
        when(repository.findByEventId(eventId)).thenReturn(Optional.of(existing));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        MediaFile updated = new ConfirmUploadUseCaseImpl(repository, DELETE_AFTER, clock)
                .confirmUpload(eventId, "media/" + eventId, 4096L, "video/mp4");

        assertThat(updated.id()).isEqualTo(existingId);
        assertThat(updated.sizeBytes()).isEqualTo(4096L);
        assertThat(updated.contentType()).isEqualTo("video/mp4");
    }
}
