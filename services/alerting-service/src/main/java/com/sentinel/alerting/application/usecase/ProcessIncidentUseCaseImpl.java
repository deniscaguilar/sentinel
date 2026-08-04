package com.sentinel.alerting.application.usecase;

import com.sentinel.alerting.application.port.in.ProcessIncidentUseCase;
import com.sentinel.alerting.application.port.out.AlertDeadLetterPublisherPort;
import com.sentinel.alerting.application.port.out.AlertRepositoryPort;
import com.sentinel.alerting.application.port.out.NotificationDeliveryException;
import com.sentinel.alerting.application.port.out.NotificationMessage;
import com.sentinel.alerting.application.port.out.NotificationRuleRepositoryPort;
import com.sentinel.alerting.application.port.out.NotificationSenderPort;
import com.sentinel.alerting.domain.model.Alert;
import com.sentinel.alerting.domain.model.IncidentAlert;
import com.sentinel.alerting.domain.model.NotificationChannel;
import com.sentinel.alerting.domain.model.NotificationRule;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * RF01-RF03: determina destinatário(s) via {@link NotificationRuleRepositoryPort} (RF02) e envia
 * a notificação pelo canal configurado (RF03). RNF01: nenhuma chamada de rede além do próprio
 * envio — chamado a partir de uma virtual thread por mensagem SQS (ver SqsIncidentConsumer), então
 * uma retentativa lenta aqui não bloqueia o processamento de outros incidentes. RNF02: falha de
 * envio é retida com backoff ({@link RetryPolicy}) e, se persistir, registrada como {@code FAILED}
 * (RF04) e publicada na fila de dead-letter — nunca propagada como exceção, para que o consumidor
 * sempre confirme (delete) a mensagem SQS de entrada uma vez que o incidente foi processado.
 */
public class ProcessIncidentUseCaseImpl implements ProcessIncidentUseCase {

    private static final Logger log = LoggerFactory.getLogger(ProcessIncidentUseCaseImpl.class);

    private final NotificationRuleRepositoryPort ruleRepository;
    private final AlertRepositoryPort alertRepository;
    private final Map<NotificationChannel, NotificationSenderPort> senders;
    private final AlertDeadLetterPublisherPort deadLetterPublisher;
    private final RetryPolicy retryPolicy;
    private final Sleeper sleeper;
    private final Clock clock;

    public ProcessIncidentUseCaseImpl(
            NotificationRuleRepositoryPort ruleRepository,
            AlertRepositoryPort alertRepository,
            Map<NotificationChannel, NotificationSenderPort> senders,
            AlertDeadLetterPublisherPort deadLetterPublisher,
            RetryPolicy retryPolicy,
            Sleeper sleeper,
            Clock clock) {
        this.ruleRepository = ruleRepository;
        this.alertRepository = alertRepository;
        this.senders = senders;
        this.deadLetterPublisher = deadLetterPublisher;
        this.retryPolicy = retryPolicy;
        this.sleeper = sleeper;
        this.clock = clock;
    }

    @Override
    public void process(IncidentAlert incident) {
        List<NotificationRule> rules = ruleRepository.findBySiteIdAndIncidentType(incident.siteId(), incident.incidentType());
        if (rules.isEmpty()) {
            log.info("Nenhuma regra de notificação configurada para site={} incidentType={} — nada a enviar (RF02)",
                    incident.siteId(), incident.incidentType());
            return;
        }

        for (NotificationRule rule : rules) {
            for (String recipient : rule.recipients()) {
                dispatch(incident, rule.channel(), recipient);
            }
        }
    }

    private void dispatch(IncidentAlert incident, NotificationChannel channel, String recipient) {
        NotificationSenderPort sender = senders.get(channel);
        if (sender == null) {
            log.error("Canal {} não tem NotificationSenderPort registrado — alerta para {} não pôde ser enviado", channel, recipient);
            persistFailure(incident, channel, recipient, "canal sem implementação registrada: " + channel);
            return;
        }

        NotificationMessage message = buildMessage(incident, recipient);
        Throwable lastFailure = attemptSend(sender, message);

        if (lastFailure == null) {
            alertRepository.save(Alert.sent(UUID.randomUUID(), incident.incidentId(), incident.siteId(), channel, recipient, clock.instant()));
        } else {
            persistFailure(incident, channel, recipient, lastFailure.getMessage());
        }
    }

    private Throwable attemptSend(NotificationSenderPort sender, NotificationMessage message) {
        Throwable lastFailure = null;
        for (int attempt = 1; attempt <= retryPolicy.maxAttempts(); attempt++) {
            try {
                sender.send(message);
                return null;
            } catch (NotificationDeliveryException e) {
                lastFailure = e;
                log.warn("Tentativa {}/{} de envio para {} falhou: {}", attempt, retryPolicy.maxAttempts(), message.recipient(), e.getMessage());
                if (attempt < retryPolicy.maxAttempts()) {
                    sleeper.sleep(retryPolicy.backoffFor(attempt));
                }
            }
        }
        return lastFailure;
    }

    private void persistFailure(IncidentAlert incident, NotificationChannel channel, String recipient, String reason) {
        Alert failed = Alert.failed(UUID.randomUUID(), incident.incidentId(), incident.siteId(), channel, recipient);
        alertRepository.save(failed);
        deadLetterPublisher.publish(failed, reason);
    }

    private NotificationMessage buildMessage(IncidentAlert incident, String recipient) {
        String subject = "Sentinel - alerta de %s".formatted(incident.incidentType());
        String body = """
                Incidente %s (%s) detectado no site %s, câmera %s.
                Primeiro evento: %s
                Último evento: %s
                Total de eventos correlacionados: %d
                """.formatted(
                incident.incidentId(), incident.incidentType(), incident.siteId(), incident.cameraId(),
                incident.firstEventAt(), incident.lastEventAt(), incident.eventCount());
        return new NotificationMessage(recipient, subject, body);
    }
}
