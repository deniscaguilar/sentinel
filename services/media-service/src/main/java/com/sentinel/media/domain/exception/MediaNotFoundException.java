package com.sentinel.media.domain.exception;

import java.util.UUID;

public class MediaNotFoundException extends RuntimeException {

    public MediaNotFoundException(UUID eventId) {
        super("Mídia não encontrada para o event_id: " + eventId);
    }
}
