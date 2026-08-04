package com.sentinel.auditcompliance.infrastructure.messaging;

import com.sentinel.auditcompliance.application.port.out.RetentionInventory;
import com.sentinel.auditcompliance.application.port.out.RetentionTargetPort;
import com.sentinel.auditcompliance.application.port.out.RetentionTargetUnavailableException;
import com.sentinel.auditcompliance.infrastructure.config.MediaServiceProperties;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Instant;

/**
 * RF03/RF04: aciona a exclusão em lote no media-service — contrato definido
 * nesta sessão ({@link MediaServiceProperties}), ainda não implementado no
 * lado do media-service (ver specs/progress.md, Bloqueios conhecidos).
 */
@Component
class MediaRetentionAdapter implements RetentionTargetPort {

    static final String RESOURCE_TYPE = "media";

    private final RestClient restClient;

    MediaRetentionAdapter(MediaServiceProperties properties) {
        this.restClient = RetentionHttpClients.build(
                properties.baseUrl(), properties.connectTimeout(), properties.readTimeout(), properties.token());
    }

    @Override
    public String resourceType() {
        return RESOURCE_TYPE;
    }

    @Override
    public RetentionInventory inspect() {
        try {
            RetentionInventoryDto dto = restClient.get()
                    .uri("/api/v1/media/retention-inventory")
                    .retrieve()
                    .body(RetentionInventoryDto.class);
            return new RetentionInventory(dto.count(), dto.oldestOccurredAt());
        } catch (RestClientException e) {
            throw unavailable(e);
        }
    }

    @Override
    public int purgeOlderThan(Instant cutoff) {
        try {
            RetentionPurgeResultDto dto = restClient.delete()
                    .uri(uriBuilder -> uriBuilder.path("/api/v1/media/retention").queryParam("olderThan", cutoff).build())
                    .retrieve()
                    .body(RetentionPurgeResultDto.class);
            return dto.deleted();
        } catch (RestClientException e) {
            throw unavailable(e);
        }
    }

    private static RetentionTargetUnavailableException unavailable(RestClientException cause) {
        return new RetentionTargetUnavailableException("media-service indisponível ao aplicar retenção", cause);
    }

    private record RetentionInventoryDto(long count, Instant oldestOccurredAt) {
    }

    private record RetentionPurgeResultDto(int deleted) {
    }
}
