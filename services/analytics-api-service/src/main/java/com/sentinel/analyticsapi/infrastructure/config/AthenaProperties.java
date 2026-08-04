package com.sentinel.analyticsapi.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * RF05: consulta de dados históricos de eventos (além do período retido em
 * RDS) via Athena sobre S3. Assume uma tabela externa do Glue Data Catalog
 * já provisionada (fora do escopo deste serviço, ver Log de decisões em
 * specs/progress.md) espelhando o envelope padrão de evento
 * (specs/00-overview.md): event_id, event_type, site_id, camera_id,
 * gateway_id, detected_at, received_at, confidence, metadata, media_ref;
 * particionada por site_id/data, conforme a convenção de dados do overview.
 *
 * {@code accessKeyId}/{@code secretAccessKey}/{@code endpointOverride} só são
 * usados quando presentes (mesmo padrão do MediaStorageProperties) — em
 * produção o cliente usa a default credentials provider chain (role da task
 * ECS Fargate).
 */
@ConfigurationProperties(prefix = "sentinel.analytics.athena")
public record AthenaProperties(
        String region,
        String endpointOverride,
        String accessKeyId,
        String secretAccessKey,
        String catalog,
        String database,
        String eventsTable,
        String workgroup,
        String outputLocation) {
}
