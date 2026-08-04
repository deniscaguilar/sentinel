package com.sentinel.alerting.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** RNF02: retry com backoff exponencial antes de considerar o envio de um alerta uma falha persistente. */
@ConfigurationProperties(prefix = "sentinel.alerting.retry")
public record RetryProperties(int maxAttempts, Duration initialBackoff) {
}
