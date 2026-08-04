package com.sentinel.cameramanagement.infrastructure.persistence.repository;

import com.sentinel.cameramanagement.application.port.out.CameraStatusHistoryRepositoryPort;
import com.sentinel.cameramanagement.domain.model.CameraStatusChange;
import com.sentinel.cameramanagement.infrastructure.persistence.entity.CameraStatusHistoryEntity;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
class CameraStatusHistoryRepositoryAdapter implements CameraStatusHistoryRepositoryPort {

    private final CameraStatusHistoryJpaRepository jpaRepository;

    CameraStatusHistoryRepositoryAdapter(CameraStatusHistoryJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public CameraStatusChange save(CameraStatusChange change) {
        return toDomain(jpaRepository.save(toEntity(change)));
    }

    @Override
    public List<CameraStatusChange> findByCameraId(UUID cameraId, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("changedAt").descending());
        return jpaRepository.findByCameraId(cameraId, pageRequest).stream()
                .map(CameraStatusHistoryRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public long countByCameraId(UUID cameraId) {
        return jpaRepository.countByCameraId(cameraId);
    }

    private static CameraStatusHistoryEntity toEntity(CameraStatusChange change) {
        return new CameraStatusHistoryEntity(
                change.id(), change.cameraId(), change.previousStatus(), change.newStatus(), change.changedAt());
    }

    private static CameraStatusChange toDomain(CameraStatusHistoryEntity entity) {
        return new CameraStatusChange(
                entity.getId(),
                entity.getCameraId(),
                entity.getPreviousStatus(),
                entity.getNewStatus(),
                entity.getChangedAt());
    }
}
