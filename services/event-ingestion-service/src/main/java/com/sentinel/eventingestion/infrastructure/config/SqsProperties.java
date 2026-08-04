package com.sentinel.eventingestion.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * RF01/RF04/RF05: filas SQS consumidas/publicadas por este serviço.
 * {@code accessKeyId}/{@code secretAccessKey} só são usados quando presentes
 * (ambiente local/testes com LocalStack) — em produção o cliente usa a
 * default credentials provider chain (role da task ECS Fargate).
 */
@ConfigurationProperties(prefix = "sentinel.messaging.sqs")
public record SqsProperties(
        String region,
        String endpointOverride,
        String accessKeyId,
        String secretAccessKey,
        String inboundQueueUrl,
        String internalQueueUrl,
        String deadLetterQueueUrl,
        int pollWaitTimeSeconds,
        int pollMaxMessages) {
}
