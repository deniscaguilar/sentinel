package com.sentinel.auth.infrastructure.config;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Rate limiting em memória para o login (RNF03). Janela fixa por chave (IP do
 * cliente). Suficiente para o piloto (instância única, ECS Fargate sem
 * auto-scaling horizontal) — se o serviço passar a rodar em múltiplas
 * instâncias, substituir por um contador compartilhado (ex.: Redis).
 */
@Component
public class LoginRateLimiter {

    private record Window(Instant startedAt, AtomicInteger attempts) {
    }

    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final LoginRateLimitProperties properties;
    private final Clock clock;

    public LoginRateLimiter(LoginRateLimitProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    public boolean tryAcquire(String key) {
        Instant now = clock.instant();
        Window window = windows.compute(key, (k, existing) -> {
            if (existing == null || Duration.between(existing.startedAt(), now).compareTo(properties.window()) >= 0) {
                return new Window(now, new AtomicInteger(0));
            }
            return existing;
        });
        return window.attempts().incrementAndGet() <= properties.maxAttempts();
    }
}
