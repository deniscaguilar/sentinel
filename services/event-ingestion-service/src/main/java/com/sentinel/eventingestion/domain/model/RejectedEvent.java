package com.sentinel.eventingestion.domain.model;

import java.time.Instant;
import java.util.UUID;

/** Evento rejeitado por schema inválido ou câmera desconhecida/inativa (RF05). */
public record RejectedEvent(UUID id, String payload, String reason, Instant receivedAt) {
}
