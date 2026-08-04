package com.sentinel.alerting.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * RF03: SNS não publica diretamente para um endereço de e-mail — só para um
 * tópico (com um destinatário inscrito nele) ou um número de telefone (SMS).
 * O adapter de e-mail ({@code SnsEmailNotificationSender}) usa um tópico
 * dedicado por destinatário, nomeado a partir de {@code topicNamePrefix} + o
 * e-mail sanitizado (ver Log de decisões em specs/progress.md desta sessão).
 */
@ConfigurationProperties(prefix = "sentinel.messaging.sns")
public record SnsProperties(
        String region,
        String endpointOverride,
        String accessKeyId,
        String secretAccessKey,
        String topicNamePrefix) {
}
