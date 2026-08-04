package com.sentinel.correlationenrichment.application.usecase;

import com.sentinel.correlationenrichment.application.port.out.IncidentAlertPublisherPort;
import com.sentinel.correlationenrichment.application.port.out.IncidentRepositoryPort;
import com.sentinel.correlationenrichment.application.port.out.RuleConfigRepositoryPort;
import com.sentinel.correlationenrichment.domain.model.EventType;
import com.sentinel.correlationenrichment.domain.model.Incident;
import com.sentinel.correlationenrichment.domain.model.RuleConfig;
import com.sentinel.correlationenrichment.domain.model.ValidatedEvent;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Sem contexto Spring — cobre RF02-RF05 orquestrados por ProcessValidatedEventUseCaseImpl. A
 * decisão de correlacionar-ou-abrir (RF02/RF03) vive atrás de
 * {@link IncidentRepositoryPort#correlate}, então aqui ela é simulada diretamente (o
 * comportamento da correlação em si — janela de dedup, incremento de contagem — é coberto por
 * IncidentTest, e a atomicidade sob concorrência pelo teste de aceitação).
 */
class ProcessValidatedEventUseCaseImplTest {

    private static final Instant NOW = Instant.parse("2026-08-03T12:00:00Z");
    private static final UUID SITE_ID = UUID.randomUUID();
    private static final UUID CAMERA_ID = UUID.randomUUID();

    private IncidentRepositoryPort incidentRepository;
    private RuleConfigRepositoryPort ruleConfigRepository;
    private IncidentAlertPublisherPort alertPublisher;
    private ProcessValidatedEventUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        incidentRepository = mock(IncidentRepositoryPort.class);
        ruleConfigRepository = mock(RuleConfigRepositoryPort.class);
        alertPublisher = mock(IncidentAlertPublisherPort.class);
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        useCase = new ProcessValidatedEventUseCaseImpl(incidentRepository, ruleConfigRepository, alertPublisher, clock);

        when(incidentRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void eventoQueAindaNaoAtingeOLimiarNaoGeraAlerta() {
        RuleConfig rule = new RuleConfig(EventType.OBJECT_ABANDONED, Duration.ofSeconds(30), 1, "stationary_seconds", 120.0);
        when(ruleConfigRepository.findByEventType(EventType.OBJECT_ABANDONED)).thenReturn(Optional.of(rule));

        Incident incident = incidentWith(1, Map.of("stationary_seconds", 100), null);
        when(incidentRepository.correlate(any(), any())).thenReturn(incident);

        ValidatedEvent event = event(EventType.OBJECT_ABANDONED, NOW, Map.of("stationary_seconds", 100));
        useCase.process(event);

        verify(incidentRepository).correlate(event, rule);
        verify(alertPublisher, never()).publish(any());
    }

    @Test
    void incidenteQueAtingeLimiarDeAlertaEhPublicadoComAlertedAtPreenchido() {
        RuleConfig rule = new RuleConfig(EventType.OBJECT_ABANDONED, Duration.ofSeconds(30), 1, "stationary_seconds", 120.0);
        when(ruleConfigRepository.findByEventType(EventType.OBJECT_ABANDONED)).thenReturn(Optional.of(rule));

        Incident incident = incidentWith(2, Map.of("stationary_seconds", 130), null);
        when(incidentRepository.correlate(any(), any())).thenReturn(incident);

        ValidatedEvent event = event(EventType.OBJECT_ABANDONED, NOW, Map.of("stationary_seconds", 130));
        useCase.process(event);

        ArgumentCaptor<Incident> captor = ArgumentCaptor.forClass(Incident.class);
        verify(alertPublisher).publish(captor.capture());
        assertThat(captor.getValue().alertedAt()).isEqualTo(NOW);
        assertThat(captor.getValue().eventCount()).isEqualTo(2);
    }

    @Test
    void incidenteJaAlertadoNaoEhRepublicado() {
        RuleConfig rule = new RuleConfig(EventType.OBJECT_ABANDONED, Duration.ofSeconds(30), 1, "stationary_seconds", 120.0);
        when(ruleConfigRepository.findByEventType(EventType.OBJECT_ABANDONED)).thenReturn(Optional.of(rule));

        Incident incident = incidentWith(3, Map.of("stationary_seconds", 160), NOW.minusSeconds(5));
        when(incidentRepository.correlate(any(), any())).thenReturn(incident);

        ValidatedEvent event = event(EventType.OBJECT_ABANDONED, NOW, Map.of("stationary_seconds", 160));
        useCase.process(event);

        verify(alertPublisher, never()).publish(any());
    }

    @Test
    void semRegraConfiguradaUsaPadraoQueAlertaComUmUnicoEvento() {
        when(ruleConfigRepository.findByEventType(EventType.DEVICE_USAGE_DETECTED)).thenReturn(Optional.empty());

        Incident incident = incidentWith(1, Map.of(), null);
        when(incidentRepository.correlate(any(), eq(RuleConfig.defaults(EventType.DEVICE_USAGE_DETECTED)))).thenReturn(incident);

        ValidatedEvent event = event(EventType.DEVICE_USAGE_DETECTED, NOW, Map.of());
        useCase.process(event);

        verify(alertPublisher).publish(any());
    }

    private static Incident incidentWith(int eventCount, Map<String, Object> metadata, Instant alertedAt) {
        Incident base = Incident.open(UUID.randomUUID(), EventType.OBJECT_ABANDONED, SITE_ID, CAMERA_ID, NOW, metadata);
        Incident withCount = eventCount > 1 ? withEventCount(base, eventCount, metadata) : base;
        return alertedAt != null ? withCount.alerted(alertedAt) : withCount;
    }

    private static Incident withEventCount(Incident incident, int eventCount, Map<String, Object> metadata) {
        Incident result = incident;
        for (int i = 1; i < eventCount; i++) {
            result = result.correlate(result.lastEventAt().plusSeconds(1), metadata);
        }
        return result;
    }

    private static ValidatedEvent event(EventType type, Instant detectedAt, Map<String, Object> metadata) {
        return new ValidatedEvent(UUID.randomUUID(), type, SITE_ID, CAMERA_ID, detectedAt, metadata);
    }
}
