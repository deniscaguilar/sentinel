package com.sentinel.devicefleet.application.port.in;

import java.time.Instant;
import java.util.UUID;

/**
 * RNF02: confirmação enviada pelo gateway no tópico MQTT de ack ({@code
 * .../commands/ack}) — contrato definido nesta sessão (specs/progress.md, Log de
 * decisões): {@code {rollout_id, gateway_id, status: "applied"|"failed",
 * applied_model_version, failure_reason, confirmed_at}}.
 */
public record RolloutAck(
        UUID rolloutId,
        UUID gatewayId,
        boolean applied,
        String appliedModelVersion,
        String failureReason,
        Instant confirmedAt) {
}
