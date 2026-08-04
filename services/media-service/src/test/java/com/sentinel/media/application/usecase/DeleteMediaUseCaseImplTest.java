package com.sentinel.media.application.usecase;

import com.sentinel.media.application.port.out.MediaFileRepositoryPort;
import com.sentinel.media.application.port.out.MediaStoragePort;
import com.sentinel.media.domain.exception.MediaNotFoundException;
import com.sentinel.media.domain.model.MediaFile;
import com.sentinel.media.domain.model.MediaStorageClass;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** RF05 — exclusão antecipada de mídia (compliance/LGPD): remove do S3 e do registro. */
@ExtendWith(MockitoExtension.class)
class DeleteMediaUseCaseImplTest {

    @Mock
    private MediaFileRepositoryPort repository;

    @Mock
    private MediaStoragePort storagePort;

    @Test
    void removeArquivoDoS3EDoRegistroQuandoMidiaExiste() {
        UUID eventId = UUID.randomUUID();
        MediaFile mediaFile = new MediaFile(
                UUID.randomUUID(), eventId, "media/" + eventId, "image/jpeg", 100L,
                MediaStorageClass.STANDARD, Instant.now(), Instant.now().plusSeconds(3600));
        when(repository.findByEventId(eventId)).thenReturn(Optional.of(mediaFile));

        new DeleteMediaUseCaseImpl(repository, storagePort).deleteMedia(eventId);

        verify(storagePort).delete(mediaFile.s3Key());
        verify(repository).deleteByEventId(eventId);
    }

    @Test
    void lancaExcecaoQuandoMidiaNaoExiste() {
        UUID eventId = UUID.randomUUID();
        when(repository.findByEventId(eventId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> new DeleteMediaUseCaseImpl(repository, storagePort).deleteMedia(eventId))
                .isInstanceOf(MediaNotFoundException.class);
    }
}
