package com.sentinel.devicefleet.application.port.out;

import com.sentinel.devicefleet.domain.model.Gateway;
import com.sentinel.devicefleet.domain.model.GatewayStatus;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface GatewayRepositoryPort {

    Gateway save(Gateway gateway);

    Optional<Gateway> findById(UUID gatewayId);

    boolean existsById(UUID gatewayId);

    /** RNF01: usado pela reconciliação periódica (RF03/RF05) — uma varredura indexada, não N consultas. */
    List<Gateway> findAll();

    /**
     * RF03: agregação no banco, não em memória — necessário para permanecer O(1) em
     * latência até 20.000 gateways. {@code siteId == null} agrega todos os sites.
     */
    Map<GatewayStatus, Long> countByStatus(UUID siteId);
}
