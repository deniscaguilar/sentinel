package com.sentinel.alerting.application.usecase;

import com.sentinel.alerting.application.port.out.AlertDeadLetterPublisherPort;
import com.sentinel.alerting.application.port.out.AlertRepositoryPort;
import com.sentinel.alerting.application.port.out.NotificationDeliveryException;
import com.sentinel.alerting.application.port.out.NotificationMessage;
import com.sentinel.alerting.application.port.out.NotificationRuleRepositoryPort;
import com.sentinel.alerting.application.port.out.NotificationSenderPort;
import com.sentinel.alerting.domain.model.Alert;
import com.sentinel.alerting.domain.model.AlertStatus;
import com.sentinel.alerting.domain.model.IncidentAlert;
import com.sentinel.alerting.domain.model.NotificationChannel;
import com.sentinel.alerting.domain.model.NotificationRule;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Cobre RF01-RF03 e RNF02 sem contexto Spring — mocka os ports (application/usecase), como definido em architecture-patterns.md. */
class ProcessIncidentUseCaseImplTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-08-03T12:00:00Z"), ZoneOffset.UTC);

    private NotificationRuleRepositoryPort ruleRepository;
    private AlertRepositoryPort alertRepository;
    private AlertDeadLetterPublisherPort deadLetterPublisher;
    private NotificationSenderPort emailSender;
    private ProcessIncidentUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        ruleRepository = mock(NotificationRuleRepositoryPort.class);
        alertRepository = mock(AlertRepositoryPort.class);
        deadLetterPublisher = mock(AlertDeadLetterPublisherPort.class);
        emailSender = mock(NotificationSenderPort.class);
        when(emailSender.channel()).thenReturn(NotificationChannel.EMAIL);
        when(alertRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        useCase = new ProcessIncidentUseCaseImpl(
                ruleRepository,
                alertRepository,
                Map.of(NotificationChannel.EMAIL, emailSender),
                deadLetterPublisher,
                new RetryPolicy(3, Duration.ofMillis(1)),
                duration -> { },
                FIXED_CLOCK);
    }

    @Test
    void enviaUmAlertaPorDestinatarioConfiguradoNaRegraDoSiteETipo() {
        UUID siteId = UUID.randomUUID();
        NotificationRule rule = new NotificationRule(
                UUID.randomUUID(), siteId, "object.abandoned", NotificationChannel.EMAIL,
                List.of("ops1@example.com", "ops2@example.com"));
        when(ruleRepository.findBySiteIdAndIncidentType(siteId, "object.abandoned")).thenReturn(List.of(rule));

        useCase.process(incident(siteId));

        verify(emailSender, times(2)).send(any());
        ArgumentCaptor<Alert> savedAlerts = ArgumentCaptor.forClass(Alert.class);
        verify(alertRepository, times(2)).save(savedAlerts.capture());
        assertThat(savedAlerts.getAllValues()).extracting(Alert::recipient)
                .containsExactlyInAnyOrder("ops1@example.com", "ops2@example.com");
        assertThat(savedAlerts.getAllValues()).allMatch(alert -> alert.status() == AlertStatus.SENT);
        verify(deadLetterPublisher, never()).publish(any(), any());
    }

    @Test
    void semRegraConfiguradaNaoEnviaNadaENaoFalha() {
        UUID siteId = UUID.randomUUID();
        when(ruleRepository.findBySiteIdAndIncidentType(siteId, "object.abandoned")).thenReturn(List.of());

        useCase.process(incident(siteId));

        verify(emailSender, never()).send(any());
        verify(alertRepository, never()).save(any());
    }

    @Test
    void reenviaComBackoffAntesDeDesistirEEntaoRegistraFalhaEDeadLetter() {
        UUID siteId = UUID.randomUUID();
        NotificationRule rule = new NotificationRule(
                UUID.randomUUID(), siteId, "object.abandoned", NotificationChannel.EMAIL, List.of("ops@example.com"));
        when(ruleRepository.findBySiteIdAndIncidentType(siteId, "object.abandoned")).thenReturn(List.of(rule));
        com.sentinel.alerting.application.port.out.NotificationDeliveryException failure =
                new NotificationDeliveryException("SNS indisponível", new RuntimeException());
        org.mockito.Mockito.doThrow(failure).when(emailSender).send(any());

        useCase.process(incident(siteId));

        verify(emailSender, times(3)).send(any());
        ArgumentCaptor<Alert> savedAlert = ArgumentCaptor.forClass(Alert.class);
        verify(alertRepository).save(savedAlert.capture());
        assertThat(savedAlert.getValue().status()).isEqualTo(AlertStatus.FAILED);
        verify(deadLetterPublisher).publish(savedAlert.getValue(), failure.getMessage());
    }

    @Test
    void sucessoAposFalhaTransitoriaNaoGeraDeadLetter() {
        UUID siteId = UUID.randomUUID();
        NotificationRule rule = new NotificationRule(
                UUID.randomUUID(), siteId, "object.abandoned", NotificationChannel.EMAIL, List.of("ops@example.com"));
        when(ruleRepository.findBySiteIdAndIncidentType(siteId, "object.abandoned")).thenReturn(List.of(rule));

        AtomicInteger callCount = new AtomicInteger();
        org.mockito.Mockito.doAnswer(invocation -> {
            if (callCount.getAndIncrement() == 0) {
                throw new NotificationDeliveryException("timeout transitório", new RuntimeException());
            }
            return null;
        }).when(emailSender).send(any());

        useCase.process(incident(siteId));

        verify(emailSender, times(2)).send(any());
        ArgumentCaptor<Alert> savedAlert = ArgumentCaptor.forClass(Alert.class);
        verify(alertRepository).save(savedAlert.capture());
        assertThat(savedAlert.getValue().status()).isEqualTo(AlertStatus.SENT);
        verify(deadLetterPublisher, never()).publish(any(), any());
    }

    @Test
    void mensagemEnviadaContemDadosDoIncidente() {
        UUID siteId = UUID.randomUUID();
        NotificationRule rule = new NotificationRule(
                UUID.randomUUID(), siteId, "object.abandoned", NotificationChannel.EMAIL, List.of("ops@example.com"));
        when(ruleRepository.findBySiteIdAndIncidentType(siteId, "object.abandoned")).thenReturn(List.of(rule));
        IncidentAlert incident = incident(siteId);

        useCase.process(incident);

        ArgumentCaptor<NotificationMessage> messageCaptor = ArgumentCaptor.forClass(NotificationMessage.class);
        verify(emailSender).send(messageCaptor.capture());
        NotificationMessage message = messageCaptor.getValue();
        assertThat(message.recipient()).isEqualTo("ops@example.com");
        assertThat(message.subject()).contains("object.abandoned");
        assertThat(message.body()).contains(incident.incidentId().toString());
    }

    private static IncidentAlert incident(UUID siteId) {
        Instant now = Instant.now();
        return new IncidentAlert(
                UUID.randomUUID(), "object.abandoned", siteId, UUID.randomUUID(), now, now, 3, Map.of("stationary_seconds", 130));
    }
}
