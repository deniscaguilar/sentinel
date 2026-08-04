package com.sentinel.cameramanagement.infrastructure.persistence.repository;

import com.sentinel.cameramanagement.infrastructure.persistence.entity.CameraStatusHistoryEntity;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface CameraStatusHistoryJpaRepository extends JpaRepository<CameraStatusHistoryEntity, UUID> {

    List<CameraStatusHistoryEntity> findByCameraId(UUID cameraId, Pageable pageable);

    long countByCameraId(UUID cameraId);
}
