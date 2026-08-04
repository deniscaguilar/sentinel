package com.sentinel.media.application.usecase;

import com.sentinel.media.application.port.in.GetViewUrlUseCase.ViewUrlIssued;
import com.sentinel.media.application.port.out.MediaFileRepositoryPort;
import com.sentinel.media.application.port.out.MediaStoragePort;
import com.sentinel.media.domain.exception.MediaNotFoundException;
import com.sentinel.media.domain.model.MediaFile;
import com.sentinel.media.domain.model.MediaStorageClass;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/** RF03 — URL pré-assinada de leitura (GET) temporária. */
@ExtendWith(MockitoExtension.class)
class GetViewUrlUseCaseImplTest {

    @Mock
    private MediaFileRepositoryPort repository;

    @Mock
    private MediaStoragePort storagePort;

    private static final Duration VIEW_URL_TTL = Duration.ofMinutes(15);

    @Test
    void emiteUrlDeLeituraQuandoMidiaExiste() {
        UUID eventId = UUID.randomUUID();
        MediaFile mediaFile = new MediaFile(
                UUID.randomUUID(), eventId, "media/" + eventId, "image/jpeg", 100L,
                MediaStorageClass.STANDARD, Instant.now(), Instant.now().plusSeconds(3600));
        when(repository.findByEventId(eventId)).thenReturn(Optional.of(mediaFile));
        when(storagePort.presignDownload(eq(mediaFile.s3Key()), eq(VIEW_URL_TTL)))
                .thenReturn(new MediaStoragePort.PresignedDownload("https://s3/presigned-get", Instant.now()));

        ViewUrlIssued issued = new GetViewUrlUseCaseImpl(repository, storagePort, VIEW_URL_TTL).getViewUrl(eventId);

        assertThat(issued.viewUrl()).isEqualTo("https://s3/presigned-get");
        assertThat(issued.expiresInSeconds()).isEqualTo(VIEW_URL_TTL.toSeconds());
    }

    @Test
    void lancaExcecaoQuandoMidiaNaoExiste() {
        UUID eventId = UUID.randomUUID();
        when(repository.findByEventId(eventId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> new GetViewUrlUseCaseImpl(repository, storagePort, VIEW_URL_TTL).getViewUrl(eventId))
                .isInstanceOf(MediaNotFoundException.class);
    }
}
