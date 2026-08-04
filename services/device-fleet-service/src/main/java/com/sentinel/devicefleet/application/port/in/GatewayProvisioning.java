package com.sentinel.devicefleet.application.port.in;

import java.util.UUID;

/**
 * RF01: resultado do provisionamento. {@code certificatePem}/{@code privateKeyPem} só
 * vêm preenchidos na primeira chamada — a AWS nunca reexpõe a chave privada depois de
 * criada, então uma segunda chamada para o mesmo gateway é idempotente (retorna o
 * registro já existente, {@code alreadyProvisioned = true}, sem credenciais novas).
 */
public record GatewayProvisioning(
        UUID gatewayId,
        String iotThingName,
        String certificateArn,
        String certificatePem,
        String privateKeyPem,
        String iotEndpoint,
        boolean alreadyProvisioned) {
}
