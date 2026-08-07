package com.sentinel.cameramanagement.domain.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CameraTest {

    @Test
    void isActiveApenasQuandoStatusForAtiva() {
        Camera camera = new Camera(
                UUID.randomUUID(), UUID.randomUUID(), "VIP 3230", "rtsp://cam", CameraStatus.ATIVA, "[]",
                Instant.now(), UUID.randomUUID());

        assertThat(camera.isActive()).isTrue();
        assertThat(camera.withStatus(CameraStatus.INATIVA).isActive()).isFalse();
        assertThat(camera.withStatus(CameraStatus.MANUTENCAO).isActive()).isFalse();
    }

    @Test
    void withStatusPreservaDemaisCampos() {
        UUID id = UUID.randomUUID();
        UUID siteId = UUID.randomUUID();
        Instant createdAt = Instant.now();
        Camera camera = new Camera(id, siteId, "VIP 3230", "rtsp://cam", CameraStatus.ATIVA, "[]", createdAt,
                UUID.randomUUID());

        Camera updated = camera.withStatus(CameraStatus.MANUTENCAO);

        assertThat(updated.id()).isEqualTo(id);
        assertThat(updated.siteId()).isEqualTo(siteId);
        assertThat(updated.model()).isEqualTo("VIP 3230");
        assertThat(updated.rtspUrl()).isEqualTo("rtsp://cam");
        assertThat(updated.zones()).isEqualTo("[]");
        assertThat(updated.createdAt()).isEqualTo(createdAt);
        assertThat(updated.status()).isEqualTo(CameraStatus.MANUTENCAO);
    }
}
