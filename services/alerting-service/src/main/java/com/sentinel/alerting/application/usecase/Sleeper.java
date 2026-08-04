package com.sentinel.alerting.application.usecase;

import java.time.Duration;

/** Indireção sobre {@code Thread.sleep} — permite testar o backoff do RNF02 sem esperar de verdade. */
@FunctionalInterface
public interface Sleeper {

    void sleep(Duration duration);

    static Sleeper real() {
        return duration -> {
            try {
                Thread.sleep(duration.toMillis());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };
    }
}
