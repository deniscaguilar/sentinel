package com.sentinel.media.application.port.in;

import java.util.UUID;

/** RF05: exclusão antecipada de mídia (compliance/LGPD). */
public interface DeleteMediaUseCase {

    void deleteMedia(UUID eventId);
}
