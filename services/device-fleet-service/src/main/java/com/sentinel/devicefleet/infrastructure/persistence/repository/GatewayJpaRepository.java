package com.sentinel.devicefleet.infrastructure.persistence.repository;

import com.sentinel.devicefleet.domain.model.GatewayStatus;
import com.sentinel.devicefleet.infrastructure.persistence.entity.GatewayEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

interface GatewayJpaRepository extends JpaRepository<GatewayEntity, UUID> {

    /** RF03/RNF01: contagem agregada no banco — não carrega os gateways em memória. */
    @Query("select g.status as status, count(g) as total from GatewayEntity g group by g.status")
    List<StatusCountProjection> countGroupedByStatus();

    interface StatusCountProjection {
        GatewayStatus getStatus();

        Long getTotal();
    }
}
