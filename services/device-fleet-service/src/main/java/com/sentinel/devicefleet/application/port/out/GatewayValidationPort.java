package com.sentinel.devicefleet.application.port.out;

import java.util.UUID;

/**
 * RF01: valida que o gateway existe (e obtém seu {@code site_id} associado) consultando
 * o camera-management-service, fonte da verdade para essa associação. Implementações
 * devem lançar {@link GatewayValidationUnavailableException} quando o serviço estiver
 * inacessível — nunca tratar indisponibilidade como "gateway não existe".
 */
public interface GatewayValidationPort {

    GatewayAssociation validate(UUID gatewayId);
}
