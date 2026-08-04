package com.sentinel.devicefleet.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * RF01/RF04: cliente da AWS IoT Device Management (registro de Thing/certificado) e do
 * IoT Data Plane (publicação de comandos). {@code endpointOverride}/{@code
 * accessKeyId}/{@code secretAccessKey} seguem o mesmo padrão dos demais serviços
 * (usados só em ambiente local/teste); em produção o cliente usa a default credentials
 * provider chain (role da task ECS Fargate). O LocalStack community não oferece os
 * serviços {@code iot}/{@code iotdata} (Pro-only, confirmado nesta sessão) — não há
 * como exercitar {@code endpointOverride} contra um LocalStack real nos testes deste
 * serviço, diferente dos demais (ver specs/progress.md, Log de decisões).
 */
@ConfigurationProperties(prefix = "sentinel.aws.iot")
public record IotProperties(
        String region,
        String endpointOverride,
        String accessKeyId,
        String secretAccessKey,
        String policyName) {
}
