package com.sentinel.eventingestion.infrastructure.config;

import com.sentinel.eventingestion.application.port.out.CameraValidationOutcome;
import com.sentinel.eventingestion.application.port.out.CameraValidationPort;

import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * RF03: valida {@code camera_id} chamando {@code GET
 * /api/v1/cameras/{id}/validate} do camera-management-service, com cache
 * local de ~60s para não sobrecarregar aquele serviço em caminho de
 * processamento de evento. Falhas de comunicação (timeout, conexão recusada,
 * 5xx) são propagadas como {@link CameraValidationUnavailableException} —
 * infraestrutura indisponível, não deve ser tratado como câmera inválida (a
 * mensagem SQS de origem não é confirmada e será reprocessada, RNF02).
 */
@Component
class CameraValidationClient implements CameraValidationPort {

    private final RestClient restClient;
    private final CameraManagementProperties properties;
    private final Clock clock;
    private final ConcurrentHashMap<UUID, CachedOutcome> cache = new ConcurrentHashMap<>();

    CameraValidationClient(CameraManagementProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(properties.connectTimeout()).build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.readTimeout());
        this.restClient = RestClient.builder().baseUrl(properties.baseUrl()).requestFactory(requestFactory).build();
    }

    @Override
    public CameraValidationOutcome validate(UUID cameraId) {
        Instant now = clock.instant();
        CachedOutcome cached = cache.get(cameraId);
        if (cached != null && cached.expiresAt.isAfter(now)) {
            return cached.outcome;
        }
        CameraValidationOutcome outcome = fetch(cameraId);
        cache.put(cameraId, new CachedOutcome(outcome, now.plus(properties.cacheTtl())));
        return outcome;
    }

    private CameraValidationOutcome fetch(UUID cameraId) {
        try {
            CameraValidationResponseDto dto = restClient.get()
                    .uri("/api/v1/cameras/{id}/validate", cameraId)
                    .retrieve()
                    .body(CameraValidationResponseDto.class);
            return new CameraValidationOutcome(dto.valid(), dto.active());
        } catch (RuntimeException e) {
            throw new CameraValidationUnavailableException(
                    "camera-management-service indisponível ao validar camera_id=" + cameraId, e);
        }
    }

    private record CachedOutcome(CameraValidationOutcome outcome, Instant expiresAt) {
    }

    private record CameraValidationResponseDto(boolean valid, boolean active) {
    }
}
