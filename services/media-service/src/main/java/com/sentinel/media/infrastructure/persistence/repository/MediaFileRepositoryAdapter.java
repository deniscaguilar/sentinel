package com.sentinel.media.infrastructure.persistence.repository;

import com.sentinel.media.application.port.out.MediaFileRepositoryPort;
import com.sentinel.media.domain.model.MediaFile;
import com.sentinel.media.domain.model.MediaStorageClass;
import com.sentinel.media.infrastructure.persistence.entity.MediaFileEntity;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
class MediaFileRepositoryAdapter implements MediaFileRepositoryPort {

    private final MediaFileJpaRepository jpaRepository;

    MediaFileRepositoryAdapter(MediaFileJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public MediaFile save(MediaFile mediaFile) {
        return toDomain(jpaRepository.save(toEntity(mediaFile)));
    }

    @Override
    public Optional<MediaFile> findByEventId(UUID eventId) {
        return jpaRepository.findByEventId(eventId).map(MediaFileRepositoryAdapter::toDomain);
    }

    @Override
    public void deleteByEventId(UUID eventId) {
        jpaRepository.deleteByEventId(eventId);
    }

    @Override
    public List<MediaFile> findByStorageClassAndUploadedAtBefore(MediaStorageClass storageClass, Instant threshold) {
        return jpaRepository.findByStorageClassAndUploadedAtBefore(storageClass, threshold).stream()
                .map(MediaFileRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public List<MediaFile> findByExpiresAtBefore(Instant threshold) {
        return jpaRepository.findByExpiresAtBefore(threshold).stream()
                .map(MediaFileRepositoryAdapter::toDomain)
                .toList();
    }

    private static MediaFileEntity toEntity(MediaFile mediaFile) {
        return new MediaFileEntity(
                mediaFile.id(),
                mediaFile.eventId(),
                mediaFile.s3Key(),
                mediaFile.contentType(),
                mediaFile.sizeBytes(),
                mediaFile.storageClass(),
                mediaFile.uploadedAt(),
                mediaFile.expiresAt());
    }

    private static MediaFile toDomain(MediaFileEntity entity) {
        return new MediaFile(
                entity.getId(),
                entity.getEventId(),
                entity.getS3Key(),
                entity.getContentType(),
                entity.getSizeBytes(),
                entity.getStorageClass(),
                entity.getUploadedAt(),
                entity.getExpiresAt());
    }
}
