package com.sentinel.devicefleet.domain.model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** RF04/RNF02: status agregado do rollout a partir dos alvos individuais. */
class RolloutStatusTest {

    @Test
    void pendenteEnquantoHouverAlvoNaoTerminal() {
        UUID rolloutId = UUID.randomUUID();
        List<RolloutTarget> targets = List.of(
                RolloutTarget.pending(UUID.randomUUID(), rolloutId, UUID.randomUUID()).markSent(java.time.Instant.now()),
                RolloutTarget.pending(UUID.randomUUID(), rolloutId, UUID.randomUUID()));

        assertThat(RolloutStatus.computeFrom(targets)).isEqualTo(RolloutStatus.PENDING);
    }

    @Test
    void completoQuandoTodosOsAlvosAplicaram() {
        UUID rolloutId = UUID.randomUUID();
        List<RolloutTarget> targets = List.of(
                RolloutTarget.pending(UUID.randomUUID(), rolloutId, UUID.randomUUID()).markApplied(java.time.Instant.now()),
                RolloutTarget.pending(UUID.randomUUID(), rolloutId, UUID.randomUUID()).markApplied(java.time.Instant.now()));

        assertThat(RolloutStatus.computeFrom(targets)).isEqualTo(RolloutStatus.COMPLETED);
    }

    @Test
    void falhaQuandoTodosTerminaisEAlgumFalhou() {
        UUID rolloutId = UUID.randomUUID();
        List<RolloutTarget> targets = List.of(
                RolloutTarget.pending(UUID.randomUUID(), rolloutId, UUID.randomUUID()).markApplied(java.time.Instant.now()),
                RolloutTarget.pending(UUID.randomUUID(), rolloutId, UUID.randomUUID()).markFailed("erro", java.time.Instant.now()));

        assertThat(RolloutStatus.computeFrom(targets)).isEqualTo(RolloutStatus.FAILED);
    }
}
