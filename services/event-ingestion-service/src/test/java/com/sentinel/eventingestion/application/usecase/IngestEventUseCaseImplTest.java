package com.sentinel.eventingestion.application.usecase;

import com.sentinel.eventingestion.application.port.out.CameraValidationOutcome;
import com.sentinel.eventingestion.application.port.out.CameraValidationPort;
import com.sentinel.eventingestion.application.port.out.DeadLetterPublisherPort;
import com.sentinel.eventingestion.application.port.out.EnvelopeValidationResult;
import com.sentinel.eventingestion.application.port.out.EventSchemaValidatorPort;
import com.sentinel.eventingestion.application.port.out.InternalEventPublisherPort;
import com.sentinel.eventingestion.application.port.out.RawEventRepositoryPort;
import com.sentinel.eventingestion.application.port.out.RejectedEventRepositoryPort;
import com.sentinel.eventingestion.domain.model.EventType;
import com.sentinel.eventingestion.domain.model.RawEvent;
import com.sentinel.eventingestion.domain.model.RejectedEvent;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Sem contexto Spring — cobre RF02-RF05 orquestrados por IngestEventUseCaseImpl. */
class IngestEventUseCaseImplTest {

    private static final String RAW_PAYLOAD = "{\"event_type\":\"person.loitering\"}";
    private static final Instant NOW = Instant.parse("2026-08-03T12:00:00Z");

    private EventSchemaValidatorPort schemaValidator;
    private CameraValidationPort cameraValidator;
    private RawEventRepositoryPort rawEventRepository;
    private RejectedEventRepositoryPort rejectedEventRepository;
    private InternalEventPublisherPort internalPublisher;
    private DeadLetterPublisherPort deadLetterPublisher;
    private IngestEventUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        schemaValidator = mock(EventSchemaValidatorPort.class);
        cameraValidator = mock(CameraValidationPort.class);
        rawEventRepository = mock(RawEventRepositoryPort.class);
        rejectedEventRepository = mock(RejectedEventRepositoryPort.class);
        internalPublisher = mock(InternalEventPublisherPort.class);
        deadLetterPublisher = mock(DeadLetterPublisherPort.class);
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        useCase = new IngestEventUseCaseImpl(
                schemaValidator, cameraValidator, rawEventRepository, rejectedEventRepository,
                internalPublisher, deadLetterPublisher, clock);

        when(rawEventRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(rejectedEventRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void eventoValidoDeCameraAtivaEhPersistidoEPublicadoNaFilaInterna() {
        RawEvent event = sampleEvent();
        when(schemaValidator.validate(RAW_PAYLOAD, NOW)).thenReturn(EnvelopeValidationResult.valid(event));
        when(cameraValidator.validate(event.cameraId())).thenReturn(new CameraValidationOutcome(true, true));

        useCase.ingest(RAW_PAYLOAD);

        verify(rawEventRepository).save(event);
        verify(internalPublisher).publish(event);
        verify(rejectedEventRepository, never()).save(any());
        verify(deadLetterPublisher, never()).publish(any());
    }

    @Test
    void schemaInvalidoEhRejeitadoSemConsultarCamera() {
        when(schemaValidator.validate(RAW_PAYLOAD, NOW))
                .thenReturn(EnvelopeValidationResult.invalid("campo obrigatório ausente: site_id"));

        useCase.ingest(RAW_PAYLOAD);

        verify(cameraValidator, never()).validate(any());
        verify(rawEventRepository, never()).save(any());
        verify(internalPublisher, never()).publish(any());

        ArgumentCaptor<RejectedEvent> captor = ArgumentCaptor.forClass(RejectedEvent.class);
        verify(rejectedEventRepository).save(captor.capture());
        verify(deadLetterPublisher).publish(captor.getValue());
        assertThat(captor.getValue().reason()).contains("site_id");
        assertThat(captor.getValue().payload()).isEqualTo(RAW_PAYLOAD);
    }

    @Test
    void cameraDesconhecidaEhRejeitada() {
        RawEvent event = sampleEvent();
        when(schemaValidator.validate(RAW_PAYLOAD, NOW)).thenReturn(EnvelopeValidationResult.valid(event));
        when(cameraValidator.validate(event.cameraId())).thenReturn(new CameraValidationOutcome(false, false));

        useCase.ingest(RAW_PAYLOAD);

        verify(rawEventRepository, never()).save(any());
        ArgumentCaptor<RejectedEvent> captor = ArgumentCaptor.forClass(RejectedEvent.class);
        verify(rejectedEventRepository).save(captor.capture());
        verify(deadLetterPublisher).publish(captor.getValue());
        assertThat(captor.getValue().reason()).contains("desconhecida");
    }

    @Test
    void cameraInativaEhRejeitada() {
        RawEvent event = sampleEvent();
        when(schemaValidator.validate(RAW_PAYLOAD, NOW)).thenReturn(EnvelopeValidationResult.valid(event));
        when(cameraValidator.validate(event.cameraId())).thenReturn(new CameraValidationOutcome(true, false));

        useCase.ingest(RAW_PAYLOAD);

        verify(rawEventRepository, never()).save(any());
        ArgumentCaptor<RejectedEvent> captor = ArgumentCaptor.forClass(RejectedEvent.class);
        verify(rejectedEventRepository).save(captor.capture());
        verify(deadLetterPublisher).publish(captor.getValue());
        assertThat(captor.getValue().reason()).contains("inativa");
    }

    @Test
    void falhaDeInfraestruturaNaValidacaoDeCameraNaoEhTratadaComoRejeicaoRnf02() {
        RawEvent event = sampleEvent();
        when(schemaValidator.validate(RAW_PAYLOAD, NOW)).thenReturn(EnvelopeValidationResult.valid(event));
        when(cameraValidator.validate(event.cameraId())).thenThrow(new RuntimeException("camera-management-service indisponível"));

        assertThatThrownBy(() -> useCase.ingest(RAW_PAYLOAD)).isInstanceOf(RuntimeException.class);

        verify(rawEventRepository, never()).save(any());
        verify(rejectedEventRepository, never()).save(any());
        verify(deadLetterPublisher, never()).publish(any());
    }

    private static RawEvent sampleEvent() {
        return new RawEvent(
                UUID.randomUUID(),
                EventType.PERSON_LOITERING,
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                NOW.minusSeconds(5),
                NOW,
                0.92,
                "{}",
                null,
                "1.0");
    }
}
