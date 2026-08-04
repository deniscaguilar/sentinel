package com.sentinel.media.application.usecase;

import com.sentinel.media.application.port.in.ApplyRetentionPolicyUseCase;
import com.sentinel.media.application.port.out.MediaFileRepositoryPort;
import com.sentinel.media.application.port.out.MediaStoragePort;
import com.sentinel.media.domain.model.MediaFile;
import com.sentinel.media.domain.model.MediaStorageClass;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

public class ApplyRetentionPolicyUseCaseImpl implements ApplyRetentionPolicyUseCase {

    private final MediaFileRepositoryPort repository;
    private final MediaStoragePort storagePort;
    private final Duration transitionAfter;
    private final Clock clock;

    public ApplyRetentionPolicyUseCaseImpl(
            MediaFileRepositoryPort repository,
            MediaStoragePort storagePort,
            Duration transitionAfter,
            Clock clock) {
        this.repository = repository;
        this.storagePort = storagePort;
        this.transitionAfter = transitionAfter;
        this.clock = clock;
    }

    @Override
    public RetentionResult applyRetentionPolicy() {
        Instant now = clock.instant();
        int deleted = deleteExpired(now);
        int transitioned = transitionEligible(now);
        return new RetentionResult(transitioned, deleted);
    }

    private int transitionEligible(Instant now) {
        Instant threshold = now.minus(transitionAfter);
        List<MediaFile> eligible =
                repository.findByStorageClassAndUploadedAtBefore(MediaStorageClass.STANDARD, threshold);

        for (MediaFile mediaFile : eligible) {
            storagePort.transitionToArchivalStorage(mediaFile.s3Key());
            repository.save(mediaFile.withStorageClass(MediaStorageClass.GLACIER_INSTANT_RETRIEVAL));
        }
        return eligible.size();
    }

    private int deleteExpired(Instant now) {
        List<MediaFile> expired = repository.findByExpiresAtBefore(now);

        for (MediaFile mediaFile : expired) {
            storagePort.delete(mediaFile.s3Key());
            repository.deleteByEventId(mediaFile.eventId());
        }
        return expired.size();
    }
}
