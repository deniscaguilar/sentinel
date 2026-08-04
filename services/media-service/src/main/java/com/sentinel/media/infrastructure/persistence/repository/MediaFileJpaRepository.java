package com.sentinel.media.infrastructure.persistence.repository;

import com.sentinel.media.domain.model.MediaStorageClass;
import com.sentinel.media.infrastructure.persistence.entity.MediaFileEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface MediaFileJpaRepository extends JpaRepository<MediaFileEntity, UUID> {

    Optional<MediaFileEntity> findByEventId(UUID eventId);

    /**
     * Derived delete queries do find-then-remove por baixo dos panos e, ao
     * contrário dos métodos herdados de {@link JpaRepository} (já
     * transacionais via {@code SimpleJpaRepository}), precisam de
     * {@code @Transactional} explícito — sem isso, o remove falha com
     * "No EntityManager with actual transaction available".
     */
    @Transactional
    void deleteByEventId(UUID eventId);

    List<MediaFileEntity> findByStorageClassAndUploadedAtBefore(MediaStorageClass storageClass, Instant threshold);

    List<MediaFileEntity> findByExpiresAtBefore(Instant threshold);
}
