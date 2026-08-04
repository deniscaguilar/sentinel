package com.sentinel.analyticsapi.application.port.out;

import java.util.Optional;
import java.util.UUID;

/**
 * Consulta o media-service (RF03 daquele spec, {@code GET
 * /api/v1/media/{eventId}/view-url}) para obter o link de visualização de uma
 * evidência. Retorna {@link Optional#empty()} tanto quando o evento não tem
 * mídia associada quanto quando o media-service está indisponível — RF03 não
 * deve derrubar a listagem de incidentes recentes por uma dependência
 * secundária (RNF01).
 */
public interface MediaLinkPort {

    Optional<String> tryGetViewUrl(UUID eventId);
}
