package com.sentinel.analyticsapi.infrastructure.config;

import com.sentinel.analyticsapi.application.port.out.IncidentQueryFilter;
import com.sentinel.analyticsapi.application.port.out.IncidentQueryPort;
import com.sentinel.analyticsapi.application.port.out.PagedResult;
import com.sentinel.analyticsapi.domain.exception.UpstreamServiceUnavailableException;
import com.sentinel.analyticsapi.domain.model.IncidentSummary;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Consulta {@code GET /api/v1/incidents} e {@code GET /api/v1/incidents/{id}}
 * do correlation-enrichment-service (RF06 daquele spec).
 */
@Component
class CorrelationEnrichmentClient implements IncidentQueryPort {

    private static final String SERVICE_NAME = "correlation-enrichment-service";

    private final RestClient restClient;

    CorrelationEnrichmentClient(IntegrationProperties properties, ForwardAuthorizationInterceptor authInterceptor) {
        this.restClient = IntegrationRestClients.build(properties.correlationEnrichment(), authInterceptor);
    }

    @Override
    public PagedResult<IncidentSummary> search(IncidentQueryFilter filter, int page, int size) {
        try {
            PagedApiResponse<IncidentResponseDto> response = restClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/api/v1/incidents")
                            .queryParamIfPresent("site_id", java.util.Optional.ofNullable(filter.siteId()))
                            .queryParamIfPresent("status", java.util.Optional.ofNullable(filter.status()))
                            .queryParamIfPresent("from", java.util.Optional.ofNullable(filter.from()))
                            .queryParamIfPresent("to", java.util.Optional.ofNullable(filter.to()))
                            .queryParam("page", page)
                            .queryParam("size", size)
                            .build())
                    .retrieve()
                    .body(new ParameterizedTypeReference<PagedApiResponse<IncidentResponseDto>>() {
                    });
            List<IncidentSummary> content = response.content().stream().map(IncidentResponseDto::toDomain).toList();
            return new PagedResult<>(content, response.page(), response.size(), response.totalElements(), response.totalPages());
        } catch (RestClientException e) {
            throw new UpstreamServiceUnavailableException(SERVICE_NAME + " indisponível ao listar incidentes", e);
        }
    }

    @Override
    public List<UUID> findEventIds(UUID incidentId) {
        try {
            IncidentDetailResponseDto detail = restClient.get()
                    .uri("/api/v1/incidents/{id}", incidentId)
                    .retrieve()
                    .body(IncidentDetailResponseDto.class);
            return detail.eventIds();
        } catch (RestClientException e) {
            throw new UpstreamServiceUnavailableException(
                    SERVICE_NAME + " indisponível ao buscar eventos do incidente " + incidentId, e);
        }
    }

    private record IncidentResponseDto(
            UUID id,
            String incidentType,
            UUID siteId,
            UUID cameraId,
            Instant firstEventAt,
            Instant lastEventAt,
            int eventCount,
            String status,
            Map<String, Object> metadata,
            Instant alertedAt) {

        IncidentSummary toDomain() {
            return new IncidentSummary(
                    id, incidentType, siteId, cameraId, firstEventAt, lastEventAt, eventCount, status, metadata, alertedAt);
        }
    }

    private record IncidentDetailResponseDto(IncidentResponseDto incident, List<UUID> eventIds) {
    }
}
