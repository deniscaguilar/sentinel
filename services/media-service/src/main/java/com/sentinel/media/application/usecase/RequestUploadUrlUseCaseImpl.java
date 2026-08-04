package com.sentinel.media.application.usecase;

import com.sentinel.media.application.port.in.RequestUploadUrlUseCase;
import com.sentinel.media.application.port.out.MediaStoragePort;
import com.sentinel.media.domain.model.MediaFile;

import java.time.Duration;
import java.util.UUID;

public class RequestUploadUrlUseCaseImpl implements RequestUploadUrlUseCase {

    private final MediaStoragePort storagePort;
    private final Duration uploadUrlTtl;

    public RequestUploadUrlUseCaseImpl(MediaStoragePort storagePort, Duration uploadUrlTtl) {
        this.storagePort = storagePort;
        this.uploadUrlTtl = uploadUrlTtl;
    }

    @Override
    public UploadUrlIssued requestUploadUrl(UUID eventId) {
        String s3Key = MediaFile.s3KeyForEvent(eventId);
        MediaStoragePort.PresignedUpload presigned = storagePort.presignUpload(s3Key, uploadUrlTtl);
        return new UploadUrlIssued(presigned.url(), s3Key, uploadUrlTtl.toSeconds());
    }
}
