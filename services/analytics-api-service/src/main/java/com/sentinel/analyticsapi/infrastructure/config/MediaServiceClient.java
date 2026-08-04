package com.sentinel.analyticsapi.infrastructure.config;

import com.sentinel.analyticsapi.application.port.out.MediaLinkPort;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Optional;
import java.util.UUID;

/**
 * Consulta {@code GET /api/v1/media/{eventId}/view-url} do media-service
 * (RF03 daquele spec). Diferente dos demais clientes deste serviço, nunca
 * propaga exceção: um 404 (sem mídia) é o caso normal para eventos sem
 * evidência (ex.: {@code person.count}), e uma falha de comunicação não pode
 * derrubar a listagem de incidentes recentes (RF03/RNF01) por uma dependência
 * secundária.
 */
@Component
class MediaServiceClient implements MediaLinkPort {

    private static final Logger log = LoggerFactory.getLogger(MediaServiceClient.class);

    private final RestClient restClient;

    MediaServiceClient(IntegrationProperties properties, ForwardAuthorizationInterceptor authInterceptor) {
        this.restClient = IntegrationRestClients.build(properties.media(), authInterceptor);
    }

    @Override
    public Optional<String> tryGetViewUrl(UUID eventId) {
        try {
            ViewUrlResponseDto dto = restClient.get()
                    .uri("/api/v1/media/{eventId}/view-url", eventId)
                    .retrieve()
                    .body(ViewUrlResponseDto.class);
            return Optional.ofNullable(dto).map(ViewUrlResponseDto::viewUrl);
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            log.warn("media-service indisponível ao buscar view-url do evento {}: {}", eventId, e.getMessage());
            return Optional.empty();
        }
    }

    private record ViewUrlResponseDto(String viewUrl, long expiresIn) {
    }
}
