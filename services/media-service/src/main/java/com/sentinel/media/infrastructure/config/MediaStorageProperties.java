package com.sentinel.media.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * RF01/RF03: bucket dedicado a mídia de eventos e prazos de expiração das URLs
 * pré-assinadas. RNF01 exige que a URL de upload expire em minutos, não horas.
 *
 * {@code accessKeyId}/{@code secretAccessKey}/{@code endpointOverride} só são
 * usados quando presentes (ambiente local/testes com LocalStack) — em produção
 * o cliente usa a default credentials provider chain (role da task ECS
 * Fargate), mesmo padrão do {@code SqsClientConfig} do event-ingestion-service.
 */
@ConfigurationProperties(prefix = "sentinel.storage.s3")
public record MediaStorageProperties(
        String bucket,
        String region,
        String endpointOverride,
        String accessKeyId,
        String secretAccessKey,
        boolean pathStyleAccessEnabled,
        Duration uploadUrlTtl,
        Duration viewUrlTtl) {
}
