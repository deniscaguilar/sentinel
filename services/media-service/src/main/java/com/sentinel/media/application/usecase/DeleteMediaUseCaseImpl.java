package com.sentinel.media.application.usecase;

import com.sentinel.media.application.port.in.DeleteMediaUseCase;
import com.sentinel.media.application.port.out.MediaFileRepositoryPort;
import com.sentinel.media.application.port.out.MediaStoragePort;
import com.sentinel.media.domain.exception.MediaNotFoundException;
import com.sentinel.media.domain.model.MediaFile;

import java.util.UUID;

public class DeleteMediaUseCaseImpl implements DeleteMediaUseCase {

    private final MediaFileRepositoryPort repository;
    private final MediaStoragePort storagePort;

    public DeleteMediaUseCaseImpl(MediaFileRepositoryPort repository, MediaStoragePort storagePort) {
        this.repository = repository;
        this.storagePort = storagePort;
    }

    @Override
    public void deleteMedia(UUID eventId) {
        MediaFile mediaFile = repository.findByEventId(eventId).orElseThrow(() -> new MediaNotFoundException(eventId));
        storagePort.delete(mediaFile.s3Key());
        repository.deleteByEventId(eventId);
    }
}
