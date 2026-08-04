package com.sentinel.media.application.port.in;

import com.sentinel.media.domain.model.MediaFile;

import java.util.UUID;

/** RF02: registrar metadado do arquivo após upload confirmado. */
public interface ConfirmUploadUseCase {

    MediaFile confirmUpload(UUID eventId, String s3Key, long sizeBytes, String contentType);
}
