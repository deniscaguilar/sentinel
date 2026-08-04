package com.sentinel.alerting.application.usecase;

import java.time.Duration;

/** RNF02: retry com backoff exponencial antes de considerar o envio uma falha persistente. */
public record RetryPolicy(int maxAttempts, Duration initialBackoff) {

    public Duration backoffFor(int attempt) {
        return initialBackoff.multipliedBy(1L << (attempt - 1));
    }

    public static RetryPolicy defaults() {
        return new RetryPolicy(3, Duration.ofMillis(500));
    }
}
