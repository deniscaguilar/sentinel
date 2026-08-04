package com.sentinel.media.application.usecase;

import com.sentinel.media.application.port.in.RequestUploadUrlUseCase.UploadUrlIssued;
import com.sentinel.media.application.port.out.MediaStoragePort;
import com.sentinel.media.domain.model.MediaFile;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/** RF01/RNF01 — URL de upload deve expirar em minutos, não horas. */
@ExtendWith(MockitoExtension.class)
class RequestUploadUrlUseCaseImplTest {

    @Mock
    private MediaStoragePort storagePort;

    private static final Duration UPLOAD_URL_TTL = Duration.ofMinutes(5);

    @Test
    void emiteUrlPreAssinadaComChaveDeterministicaPorEvento() {
        UUID eventId = UUID.randomUUID();
        String expectedKey = MediaFile.s3KeyForEvent(eventId);
        Instant expiration = Instant.now().plus(UPLOAD_URL_TTL);
        when(storagePort.presignUpload(eq(expectedKey), eq(UPLOAD_URL_TTL)))
                .thenReturn(new MediaStoragePort.PresignedUpload("https://s3/presigned-put", expiration));

        UploadUrlIssued issued = new RequestUploadUrlUseCaseImpl(storagePort, UPLOAD_URL_TTL)
                .requestUploadUrl(eventId);

        assertThat(issued.uploadUrl()).isEqualTo("https://s3/presigned-put");
        assertThat(issued.s3Key()).isEqualTo(expectedKey);
        assertThat(issued.expiresInSeconds()).isEqualTo(UPLOAD_URL_TTL.toSeconds());
    }
}
