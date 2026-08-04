package com.sentinel.alerting.infrastructure.messaging;

import com.sentinel.alerting.application.port.out.NotificationDeliveryException;
import com.sentinel.alerting.application.port.out.NotificationMessage;
import com.sentinel.alerting.application.port.out.NotificationSenderPort;
import com.sentinel.alerting.domain.model.NotificationChannel;
import com.sentinel.alerting.infrastructure.config.SnsProperties;

import org.springframework.stereotype.Component;

import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.CreateTopicRequest;
import software.amazon.awssdk.services.sns.model.PublishRequest;
import software.amazon.awssdk.services.sns.model.SubscribeRequest;

/**
 * RF03: envio de e-mail via SNS. A API do SNS não publica diretamente para um
 * endereço de e-mail (só para um tópico ou, no caso de SMS, um número de
 * telefone — ver {@code PublishRequest.Builder}, confirmado via javap nesta
 * sessão) — por isso cada destinatário tem um tópico próprio, criado e
 * inscrito de forma idempotente (CreateTopic com o mesmo nome retorna o
 * mesmo ARN; Subscribe com o mesmo endpoint/protocolo não duplica a
 * inscrição) antes do Publish. Uma inscrição nova fica "PendingConfirmation"
 * até o destinatário confirmar por e-mail — esta chamada published com
 * sucesso não garante entrega para um destinatário ainda não confirmado;
 * RNF01 (30s) é sobre o tempo até o Publish, não sobre a confirmação humana
 * da inscrição (fora do controle deste serviço). Ver Log de decisões em
 * specs/progress.md desta sessão.
 */
@Component
class SnsEmailNotificationSender implements NotificationSenderPort {

    private static final String PROTOCOL_EMAIL = "email";

    private final SnsClient snsClient;
    private final SnsProperties properties;

    SnsEmailNotificationSender(SnsClient snsClient, SnsProperties properties) {
        this.snsClient = snsClient;
        this.properties = properties;
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public void send(NotificationMessage message) {
        try {
            String topicArn = ensureTopic(message.recipient());
            ensureSubscription(topicArn, message.recipient());
            snsClient.publish(PublishRequest.builder()
                    .topicArn(topicArn)
                    .subject(message.subject())
                    .message(message.body())
                    .build());
        } catch (SdkException e) {
            throw new NotificationDeliveryException("Falha ao publicar e-mail via SNS para " + message.recipient(), e);
        }
    }

    private String ensureTopic(String recipient) {
        return snsClient.createTopic(CreateTopicRequest.builder().name(topicNameFor(recipient)).build()).topicArn();
    }

    private void ensureSubscription(String topicArn, String recipient) {
        snsClient.subscribe(SubscribeRequest.builder()
                .topicArn(topicArn)
                .protocol(PROTOCOL_EMAIL)
                .endpoint(recipient)
                .build());
    }

    private String topicNameFor(String recipient) {
        String sanitized = recipient.toLowerCase().replaceAll("[^a-z0-9_-]", "-");
        return properties.topicNamePrefix() + sanitized;
    }
}
