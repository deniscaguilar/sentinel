package com.sentinel.auditcompliance.application.port.out;

import java.time.Instant;

/** RF04: o que existe hoje em um alvo de retenção — contagem e item mais antigo. */
public record RetentionInventory(long activeCount, Instant oldestOccurredAt) {

    public static RetentionInventory empty() {
        return new RetentionInventory(0L, null);
    }
}
