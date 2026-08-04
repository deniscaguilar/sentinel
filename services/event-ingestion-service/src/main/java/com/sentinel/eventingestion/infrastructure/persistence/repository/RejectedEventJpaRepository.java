package com.sentinel.eventingestion.infrastructure.persistence.repository;

import com.sentinel.eventingestion.infrastructure.persistence.entity.RejectedEventEntity;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface RejectedEventJpaRepository extends JpaRepository<RejectedEventEntity, UUID> {

    Page<RejectedEventEntity> findAllByOrderByReceivedAtDesc(Pageable pageable);
}
