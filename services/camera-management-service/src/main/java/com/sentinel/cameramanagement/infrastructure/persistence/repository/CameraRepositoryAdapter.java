package com.sentinel.cameramanagement.infrastructure.persistence.repository;

import com.sentinel.cameramanagement.application.port.out.CameraRepositoryPort;
import com.sentinel.cameramanagement.domain.model.Camera;
import com.sentinel.cameramanagement.infrastructure.persistence.entity.CameraEntity;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
class CameraRepositoryAdapter implements CameraRepositoryPort {

    private final CameraJpaRepository jpaRepository;

    CameraRepositoryAdapter(CameraJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Camera save(Camera camera) {
        return toDomain(jpaRepository.save(toEntity(camera)));
    }

    @Override
    public Optional<Camera> findById(UUID id) {
        return jpaRepository.findById(id).map(CameraRepositoryAdapter::toDomain);
    }

    @Override
    public List<Camera> findBySiteId(UUID siteId, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("createdAt").ascending());
        return jpaRepository.findBySiteId(siteId, pageRequest).stream()
                .map(CameraRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public long countBySiteId(UUID siteId) {
        return jpaRepository.countBySiteId(siteId);
    }

    @Override
    public boolean existsById(UUID id) {
        return jpaRepository.existsById(id);
    }

    private static CameraEntity toEntity(Camera camera) {
        return new CameraEntity(
                camera.id(),
                camera.siteId(),
                camera.model(),
                camera.rtspUrl(),
                camera.status(),
                camera.zones(),
                camera.createdAt(),
                camera.tenantId());
    }

    private static Camera toDomain(CameraEntity entity) {
        return new Camera(
                entity.getId(),
                entity.getSiteId(),
                entity.getModel(),
                entity.getRtspUrl(),
                entity.getStatus(),
                entity.getZones(),
                entity.getCreatedAt(),
                entity.getTenantId());
    }
}
