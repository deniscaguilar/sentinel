package com.sentinel.alerting.domain.model;

/** RF04: status de entrega de um alerta — não confundir com reconhecimento (RF05, ver {@link Alert#acknowledgedAt()}). */
public enum AlertStatus {
    SENT,
    FAILED
}
