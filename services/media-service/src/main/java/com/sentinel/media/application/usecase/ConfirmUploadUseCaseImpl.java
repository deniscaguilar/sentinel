package com.sentinel.media.application.usecase;

import com.sentinel.media.application.port.in.ConfirmUploadUseCase;
import com.sentinel.media.application.port.out.MediaFileRepositoryPort;
import com.sentinel.media.domain.model.MediaFile;
import com.sentinel.media.domain.model.MediaStorageClass;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

public class ConfirmUploadUseCaseImpl implements ConfirmUploadUseCase {

    private final MediaFileRepositoryPort repository;
    private final Duration retentionDeleteAfter;
    private final Clock clock;

    public ConfirmUploadUseCaseImpl(
            MediaFileRepositoryPort repository, Duration retentionDeleteAfter, Clock clock) {
        this.repository = repository;
        this.retentionDeleteAfter = retentionDeleteAfter;
        this.clock = clock;
    }

    /** Idempotente: uma nova confirmação para o mesmo event_id substitui o registro anterior. */
    @Override
    public MediaFile confirmUpload(UUID eventId, String s3Key, long sizeBytes, String contentType) {
        UUID id = repository.findByEventId(eventId).map(MediaFile::id).orElseGet(UUID::randomUUID);
        Instant now = clock.instant();

        MediaFile mediaFile = new MediaFile(
                id,
                eventId,
                s3Key,
                contentType,
                sizeBytes,
                MediaStorageClass.STANDARD,
                now,
                now.plus(retentionDeleteAfter));

        return repository.save(mediaFile);
    }
}
