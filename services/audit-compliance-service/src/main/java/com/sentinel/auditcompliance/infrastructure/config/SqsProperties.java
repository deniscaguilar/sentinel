package com.sentinel.auditcompliance.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * RF01: fila de eventos de auditoria consumida deste serviço ({@code
 * audit-inbound}, contrato definido nesta sessão — ver
 * AuditEventEnvelopeParser). {@code accessKeyId}/{@code secretAccessKey} só
 * são usados quando presentes (ambiente local/testes com LocalStack) — mesmo
 * padrão dos demais serviços.
 */
@ConfigurationProperties(prefix = "sentinel.messaging.sqs")
public record SqsProperties(
        String region,
        String endpointOverride,
        String accessKeyId,
        String secretAccessKey,
        String inboundQueueUrl,
        int pollWaitTimeSeconds,
        int pollMaxMessages) {
}
