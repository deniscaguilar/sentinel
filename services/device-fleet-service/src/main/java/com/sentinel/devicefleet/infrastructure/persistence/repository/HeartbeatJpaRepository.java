package com.sentinel.devicefleet.infrastructure.persistence.repository;

import com.sentinel.devicefleet.infrastructure.persistence.entity.HeartbeatEntity;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface HeartbeatJpaRepository extends JpaRepository<HeartbeatEntity, Long> {

    List<HeartbeatEntity> findByGatewayIdOrderByReceivedAtDesc(UUID gatewayId, Pageable pageable);
}
