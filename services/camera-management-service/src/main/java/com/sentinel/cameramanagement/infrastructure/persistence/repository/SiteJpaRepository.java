package com.sentinel.cameramanagement.infrastructure.persistence.repository;

import com.sentinel.cameramanagement.infrastructure.persistence.entity.SiteEntity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface SiteJpaRepository extends JpaRepository<SiteEntity, UUID> {
}
