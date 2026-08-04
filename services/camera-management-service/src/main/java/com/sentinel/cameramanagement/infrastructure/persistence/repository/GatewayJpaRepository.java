package com.sentinel.cameramanagement.infrastructure.persistence.repository;

import com.sentinel.cameramanagement.infrastructure.persistence.entity.GatewayEntity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface GatewayJpaRepository extends JpaRepository<GatewayEntity, UUID> {
}
