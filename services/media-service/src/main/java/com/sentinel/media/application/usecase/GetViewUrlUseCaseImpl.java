package com.sentinel.media.application.usecase;

import com.sentinel.media.application.port.in.GetViewUrlUseCase;
import com.sentinel.media.application.port.out.MediaFileRepositoryPort;
import com.sentinel.media.application.port.out.MediaStoragePort;
import com.sentinel.media.domain.exception.MediaNotFoundException;
import com.sentinel.media.domain.model.MediaFile;

import java.time.Duration;
import java.util.UUID;

public class GetViewUrlUseCaseImpl implements GetViewUrlUseCase {

    private final MediaFileRepositoryPort repository;
    private final MediaStoragePort storagePort;
    private final Duration viewUrlTtl;

    public GetViewUrlUseCaseImpl(
            MediaFileRepositoryPort repository, MediaStoragePort storagePort, Duration viewUrlTtl) {
        this.repository = repository;
        this.storagePort = storagePort;
        this.viewUrlTtl = viewUrlTtl;
    }

    @Override
    public ViewUrlIssued getViewUrl(UUID eventId) {
        MediaFile mediaFile = repository.findByEventId(eventId).orElseThrow(() -> new MediaNotFoundException(eventId));
        MediaStoragePort.PresignedDownload presigned = storagePort.presignDownload(mediaFile.s3Key(), viewUrlTtl);
        return new ViewUrlIssued(presigned.url(), viewUrlTtl.toSeconds());
    }
}
