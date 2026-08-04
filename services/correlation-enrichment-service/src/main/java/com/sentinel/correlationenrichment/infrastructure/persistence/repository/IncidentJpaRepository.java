package com.sentinel.correlationenrichment.infrastructure.persistence.repository;

import com.sentinel.correlationenrichment.domain.model.EventType;
import com.sentinel.correlationenrichment.domain.model.IncidentStatus;
import com.sentinel.correlationenrichment.infrastructure.persistence.entity.IncidentEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

interface IncidentJpaRepository extends JpaRepository<IncidentEntity, UUID>, JpaSpecificationExecutor<IncidentEntity> {

    Optional<IncidentEntity> findFirstByIncidentTypeAndSiteIdAndCameraIdAndStatusOrderByLastEventAtDesc(
            EventType incidentType, UUID siteId, UUID cameraId, IncidentStatus status);

    /** @Modifying, diferente dos métodos herdados de JpaRepository, precisa de @Transactional explícito (ver media-service). */
    @Transactional
    @Modifying
    @Query("UPDATE IncidentEntity i SET i.status = com.sentinel.correlationenrichment.domain.model.IncidentStatus.CLOSED "
            + "WHERE i.incidentType = :incidentType AND i.status = com.sentinel.correlationenrichment.domain.model.IncidentStatus.OPEN "
            + "AND i.lastEventAt < :cutoff")
    int closeStale(@Param("incidentType") EventType incidentType, @Param("cutoff") Instant cutoff);

    /**
     * Lock consultivo do Postgres, escopado à transação corrente (liberado automaticamente no
     * commit/rollback) — serializa o find-or-create de incidente por (tipo, site, câmera) entre
     * mensagens SQS processadas em paralelo (RNF02), evitando lost update em {@code event_count}.
     */
    @Query(value = "SELECT pg_advisory_xact_lock(:key)", nativeQuery = true)
    void acquireCorrelationLock(@Param("key") long key);
}
