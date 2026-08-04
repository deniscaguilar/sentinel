package com.sentinel.devicefleet.infrastructure.config;

import com.sentinel.devicefleet.application.port.out.GatewayAssociation;
import com.sentinel.devicefleet.application.port.out.GatewayValidationPort;
import com.sentinel.devicefleet.application.port.out.GatewayValidationUnavailableException;

import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpClient;
import java.util.UUID;

/**
 * RF01: valida o gateway (e obtém seu site associado) consultando {@code GET
 * /api/v1/gateways/{id}} do camera-management-service — não há um endpoint {@code
 * /validate} dedicado para gateways naquele serviço (diferente de câmeras, RF04
 * daquele spec), então a validação usa o endpoint de consulta padrão. 404 é tratado
 * como resultado de negócio ("gateway não existe"); timeout/conexão recusada/5xx
 * propagam como {@link GatewayValidationUnavailableException} — RF01 é uma chamada
 * síncrona única no provisionamento, não em caminho de alto volume, então não há
 * cache local aqui (diferente do CameraValidationClient do event-ingestion-service).
 */
@Component
class GatewayValidationClient implements GatewayValidationPort {

    private static final int NOT_FOUND_STATUS = 404;

    private final RestClient restClient;

    GatewayValidationClient(CameraManagementProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(properties.connectTimeout()).build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.readTimeout());
        this.restClient = RestClient.builder().baseUrl(properties.baseUrl()).requestFactory(requestFactory).build();
    }

    @Override
    public GatewayAssociation validate(UUID gatewayId) {
        try {
            GatewayResponseDto dto = restClient.get()
                    .uri("/api/v1/gateways/{id}", gatewayId)
                    .retrieve()
                    .body(GatewayResponseDto.class);
            return GatewayAssociation.of(dto.siteId());
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == NOT_FOUND_STATUS) {
                return GatewayAssociation.notFound();
            }
            throw unavailable(gatewayId, e);
        } catch (RuntimeException e) {
            throw unavailable(gatewayId, e);
        }
    }

    private static GatewayValidationUnavailableException unavailable(UUID gatewayId, RuntimeException cause) {
        return new GatewayValidationUnavailableException(
                "camera-management-service indisponível ao validar gateway_id=" + gatewayId, cause);
    }

    private record GatewayResponseDto(UUID id, UUID siteId) {
    }
}
