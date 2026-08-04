package com.sentinel.media.domain.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MediaFileTest {

    @Test
    void s3KeyForEventEhDeterministicoPorEvento() {
        UUID eventId = UUID.randomUUID();

        String key = MediaFile.s3KeyForEvent(eventId);

        assertThat(key).isEqualTo("media/" + eventId);
        assertThat(MediaFile.s3KeyForEvent(eventId)).isEqualTo(key);
    }

    @Test
    void withStorageClassPreservaDemaisCampos() {
        UUID id = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();
        Instant uploadedAt = Instant.now();
        Instant expiresAt = uploadedAt.plusSeconds(3600);
        MediaFile mediaFile = new MediaFile(
                id, eventId, "media/" + eventId, "image/jpeg", 1024L,
                MediaStorageClass.STANDARD, uploadedAt, expiresAt);

        MediaFile updated = mediaFile.withStorageClass(MediaStorageClass.GLACIER_INSTANT_RETRIEVAL);

        assertThat(updated.id()).isEqualTo(id);
        assertThat(updated.eventId()).isEqualTo(eventId);
        assertThat(updated.s3Key()).isEqualTo(mediaFile.s3Key());
        assertThat(updated.contentType()).isEqualTo("image/jpeg");
        assertThat(updated.sizeBytes()).isEqualTo(1024L);
        assertThat(updated.uploadedAt()).isEqualTo(uploadedAt);
        assertThat(updated.expiresAt()).isEqualTo(expiresAt);
        assertThat(updated.storageClass()).isEqualTo(MediaStorageClass.GLACIER_INSTANT_RETRIEVAL);
    }
}
