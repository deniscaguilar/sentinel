package com.sentinel.media.application.port.out;

import com.sentinel.media.domain.model.MediaFile;
import com.sentinel.media.domain.model.MediaStorageClass;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MediaFileRepositoryPort {

    MediaFile save(MediaFile mediaFile);

    Optional<MediaFile> findByEventId(UUID eventId);

    void deleteByEventId(UUID eventId);

    /** RF04: candidatos à transição de classe de armazenamento (ainda em {@code storageClass}, enviados há mais de N dias). */
    List<MediaFile> findByStorageClassAndUploadedAtBefore(MediaStorageClass storageClass, Instant threshold);

    /** RF04: candidatos à exclusão definitiva ({@code expiresAt} já vencido). */
    List<MediaFile> findByExpiresAtBefore(Instant threshold);
}
