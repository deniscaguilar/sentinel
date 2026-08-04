package com.sentinel.media.application.port.in;

import java.util.UUID;

/** RF01: emitir URL pré-assinada de upload (PUT), dado um event_id esperado. */
public interface RequestUploadUrlUseCase {

    UploadUrlIssued requestUploadUrl(UUID eventId);

    record UploadUrlIssued(String uploadUrl, String s3Key, long expiresInSeconds) {
    }
}
