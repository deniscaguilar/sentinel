package com.sentinel.devicefleet.infrastructure.persistence.repository;

import com.sentinel.devicefleet.domain.model.GatewayStatus;
import com.sentinel.devicefleet.infrastructure.persistence.entity.GatewayEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

interface GatewayJpaRepository extends JpaRepository<GatewayEntity, UUID> {

    /**
     * RF03/RNF01: contagem agregada no banco — não carrega os gateways em memória.
     * {@code siteId} nulo agrega todos os sites (dashboard sempre passa um site
     * selecionado — ver specs/11-dashboard-spec.md).
     */
    @Query("select g.status as status, count(g) as total from GatewayEntity g "
            + "where :siteId is null or g.siteId = :siteId group by g.status")
    List<StatusCountProjection> countGroupedByStatus(@Param("siteId") UUID siteId);

    interface StatusCountProjection {
        GatewayStatus getStatus();

        Long getTotal();
    }
}
