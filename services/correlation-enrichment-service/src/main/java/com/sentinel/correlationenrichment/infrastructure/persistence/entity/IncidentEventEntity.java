package com.sentinel.correlationenrichment.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.UUID;

/**
 * Vínculo entre um incidente e cada evento bruto que o originou (RF03). O
 * spec lista {@code incident_events(incident_id, event_id)} sem chave técnica
 * própria; aqui foi adicionado um {@code id uuid} PK, mesmo precedente de
 * media-service ao estender colunas além do "Modelo de dados" ilustrativo do
 * spec (ver Log de decisões).
 */
@Entity
@Table(
        name = "incident_events",
        schema = "correlation",
        uniqueConstraints = @UniqueConstraint(columnNames = {"incident_id", "event_id"}))
public class IncidentEventEntity {

    @Id
    private UUID id;

    @Column(name = "incident_id", nullable = false)
    private UUID incidentId;

    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    protected IncidentEventEntity() {
    }

    public IncidentEventEntity(UUID id, UUID incidentId, UUID eventId) {
        this.id = id;
        this.incidentId = incidentId;
        this.eventId = eventId;
    }

    public UUID getId() {
        return id;
    }

    public UUID getIncidentId() {
        return incidentId;
    }

    public UUID getEventId() {
        return eventId;
    }
}
