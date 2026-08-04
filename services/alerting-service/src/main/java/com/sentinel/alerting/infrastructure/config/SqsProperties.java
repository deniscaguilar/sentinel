package com.sentinel.alerting.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * RF01: fila de incidentes alertáveis consumida deste serviço (publicada pelo
 * correlation-enrichment-service, {@code alerting-inbound}). RNF02: fila de
 * dead-letter para falhas de envio persistentes (não confundir com uma
 * redrive policy nativa do SQS sobre {@code inboundQueueUrl} — esta fila
 * recebe alertas cujo processamento terminou mas cujo envio esgotou as
 * tentativas de retry, ver ProcessIncidentUseCaseImpl). {@code accessKeyId}/
 * {@code secretAccessKey} só são usados quando presentes (ambiente local/
 * testes com LocalStack) — mesmo padrão dos demais serviços.
 */
@ConfigurationProperties(prefix = "sentinel.messaging.sqs")
public record SqsProperties(
        String region,
        String endpointOverride,
        String accessKeyId,
        String secretAccessKey,
        String inboundQueueUrl,
        String deadLetterQueueUrl,
        int pollWaitTimeSeconds,
        int pollMaxMessages) {
}
