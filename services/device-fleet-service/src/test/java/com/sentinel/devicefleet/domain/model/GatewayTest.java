package com.sentinel.devicefleet.domain.model;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** RF03: cobre o cálculo de status a partir do último heartbeat (ou provisionamento, se nenhum ainda). */
class GatewayTest {

    private static final Duration DELAYED_AFTER = Duration.ofMinutes(5);
    private static final Duration OFFLINE_AFTER = Duration.ofMinutes(15);

    @Test
    void heartbeatRecenteEhOnline() {
        Instant now = Instant.parse("2026-08-03T12:00:00Z");
        Gateway gateway = Gateway.provisioned(UUID.randomUUID(), UUID.randomUUID(), "thing", "arn", now.minus(Duration.ofHours(1)))
                .withHeartbeat(now.minusSeconds(30));

        assertThat(gateway.computeStatus(now, DELAYED_AFTER, OFFLINE_AFTER)).isEqualTo(GatewayStatus.ONLINE);
    }

    @Test
    void semHeartbeatEntre5E15MinutosEhAtrasado() {
        Instant now = Instant.parse("2026-08-03T12:00:00Z");
        Gateway gateway = Gateway.provisioned(UUID.randomUUID(), UUID.randomUUID(), "thing", "arn", now.minus(Duration.ofMinutes(10)));

        assertThat(gateway.computeStatus(now, DELAYED_AFTER, OFFLINE_AFTER)).isEqualTo(GatewayStatus.DELAYED);
    }

    @Test
    void semHeartbeatPorMaisDe15MinutosEhOffline() {
        Instant now = Instant.parse("2026-08-03T12:00:00Z");
        Gateway gateway = Gateway.provisioned(UUID.randomUUID(), UUID.randomUUID(), "thing", "arn", now.minus(Duration.ofMinutes(20)));

        assertThat(gateway.computeStatus(now, DELAYED_AFTER, OFFLINE_AFTER)).isEqualTo(GatewayStatus.OFFLINE);
    }

    @Test
    void heartbeatRecebidoLimpaOEpisodioDeOfflineAnterior() {
        Instant now = Instant.parse("2026-08-03T12:00:00Z");
        Gateway offline = Gateway.provisioned(UUID.randomUUID(), UUID.randomUUID(), "thing", "arn", now.minus(Duration.ofMinutes(30)))
                .withStatus(GatewayStatus.OFFLINE)
                .withOfflineAlertedAt(now.minus(Duration.ofMinutes(20)));

        Gateway recovered = offline.withHeartbeat(now);

        assertThat(recovered.status()).isEqualTo(GatewayStatus.ONLINE);
        assertThat(recovered.offlineAlertedAt()).isNull();
    }
}
