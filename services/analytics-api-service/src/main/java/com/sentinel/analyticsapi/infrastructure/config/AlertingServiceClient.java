package com.sentinel.analyticsapi.infrastructure.config;

import com.sentinel.analyticsapi.application.port.out.AlertQueryFilter;
import com.sentinel.analyticsapi.application.port.out.AlertQueryPort;
import com.sentinel.analyticsapi.application.port.out.PagedResult;
import com.sentinel.analyticsapi.domain.exception.UpstreamServiceUnavailableException;
import com.sentinel.analyticsapi.domain.model.AlertSummary;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Consulta {@code GET /api/v1/alerts} do alerting-service (RF04 daquele spec). */
@Component
class AlertingServiceClient implements AlertQueryPort {

    private static final String SERVICE_NAME = "alerting-service";

    private final RestClient restClient;

    AlertingServiceClient(IntegrationProperties properties, ForwardAuthorizationInterceptor authInterceptor) {
        this.restClient = IntegrationRestClients.build(properties.alerting(), authInterceptor);
    }

    @Override
    public PagedResult<AlertSummary> search(AlertQueryFilter filter, int page, int size) {
        try {
            PagedApiResponse<AlertResponseDto> response = restClient.get()
                    .uri(uriBuilder -> uriBuilder.path("/api/v1/alerts")
                            .queryParamIfPresent("site_id", Optional.ofNullable(filter.siteId()))
                            .queryParamIfPresent("status", Optional.ofNullable(filter.status()))
                            .queryParamIfPresent("from", Optional.ofNullable(filter.from()))
                            .queryParamIfPresent("to", Optional.ofNullable(filter.to()))
                            .queryParam("page", page)
                            .queryParam("size", size)
                            .build())
                    .retrieve()
                    .body(new ParameterizedTypeReference<PagedApiResponse<AlertResponseDto>>() {
                    });
            List<AlertSummary> content = response.content().stream().map(AlertResponseDto::toDomain).toList();
            return new PagedResult<>(content, response.page(), response.size(), response.totalElements(), response.totalPages());
        } catch (RestClientException e) {
            throw new UpstreamServiceUnavailableException(SERVICE_NAME + " indisponível ao listar alertas", e);
        }
    }

    private record AlertResponseDto(
            UUID id,
            UUID incidentId,
            UUID siteId,
            String channel,
            String recipient,
            String status,
            Instant sentAt,
            Instant acknowledgedAt,
            UUID acknowledgedBy) {

        AlertSummary toDomain() {
            return new AlertSummary(id, incidentId, siteId, channel, recipient, status, sentAt, acknowledgedAt, acknowledgedBy);
        }
    }
}
