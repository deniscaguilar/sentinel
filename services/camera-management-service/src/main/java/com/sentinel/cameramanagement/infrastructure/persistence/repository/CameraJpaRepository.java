package com.sentinel.cameramanagement.infrastructure.persistence.repository;

import com.sentinel.cameramanagement.infrastructure.persistence.entity.CameraEntity;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface CameraJpaRepository extends JpaRepository<CameraEntity, UUID> {

    List<CameraEntity> findBySiteId(UUID siteId, Pageable pageable);

    long countBySiteId(UUID siteId);
}
