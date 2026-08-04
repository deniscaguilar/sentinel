package com.sentinel.cameramanagement.infrastructure.persistence.repository;

import com.sentinel.cameramanagement.infrastructure.persistence.entity.GatewayCameraEntity;
import com.sentinel.cameramanagement.infrastructure.persistence.entity.GatewayCameraId;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface GatewayCameraJpaRepository extends JpaRepository<GatewayCameraEntity, GatewayCameraId> {

    List<GatewayCameraEntity> findByGatewayId(UUID gatewayId);

    void deleteByGatewayId(UUID gatewayId);
}
