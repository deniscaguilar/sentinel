package com.sentinel.media.application.port.in;

import java.util.UUID;

/** RF03: emitir URL pré-assinada de leitura (GET) temporária. */
public interface GetViewUrlUseCase {

    ViewUrlIssued getViewUrl(UUID eventId);

    record ViewUrlIssued(String viewUrl, long expiresInSeconds) {
    }
}
