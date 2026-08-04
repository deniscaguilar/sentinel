package com.sentinel.devicefleet.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * RF02: fila de telemetria (para onde a regra do IoT Core roteia o tópico {@code
 * .../telemetry}). RNF02: fila de confirmação de rollout (tópico {@code
 * .../commands/ack}, definido nesta sessão — não existia no spec original). RF05:
 * fila de entrada do alerting-service ({@code alerting-inbound}). {@code
 * accessKeyId}/{@code secretAccessKey} só usados quando presentes (ambiente local/
 * testes com LocalStack) — mesmo padrão dos demais serviços.
 */
@ConfigurationProperties(prefix = "sentinel.messaging.sqs")
public record SqsProperties(
        String region,
        String endpointOverride,
        String accessKeyId,
        String secretAccessKey,
        String telemetryInboundQueueUrl,
        String rolloutAckInboundQueueUrl,
        String alertingOutboundQueueUrl,
        int pollWaitTimeSeconds,
        int pollMaxMessages) {
}
