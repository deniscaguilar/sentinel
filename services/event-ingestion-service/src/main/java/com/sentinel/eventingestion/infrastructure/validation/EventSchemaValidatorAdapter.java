package com.sentinel.eventingestion.infrastructure.validation;

import com.networknt.schema.Error;
import com.networknt.schema.InputFormat;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;

import com.sentinel.eventingestion.application.port.out.EnvelopeValidationResult;
import com.sentinel.eventingestion.application.port.out.EventSchemaValidatorPort;
import com.sentinel.eventingestion.domain.model.EventType;
import com.sentinel.eventingestion.domain.model.RawEvent;

import org.springframework.stereotype.Component;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * RF02: valida o payload bruto contra o JSON Schema do envelope padrão
 * (specs/00-overview.md) e contra o schema específico do {@code event_type}
 * (atualmente placeholders — ver specs/progress.md, log de decisões).
 *
 * {@code received_at} é sempre sobrescrito com o instante em que este serviço
 * recebeu a mensagem, não com o valor (se algum) enviado pelo produtor — é
 * este serviço que representa a "porta de entrada na nuvem" referida pelo
 * contrato do envelope.
 */
@Component
public class EventSchemaValidatorAdapter implements EventSchemaValidatorPort {

    private static final String FIELD_RECEIVED_AT = "received_at";

    private final ObjectMapper objectMapper;
    private final Schema envelopeSchema;
    private final Map<EventType, Schema> metadataSchemas = new EnumMap<>(EventType.class);

    public EventSchemaValidatorAdapter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        SchemaRegistry registry = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12);
        this.envelopeSchema = registry.getSchema(
                readClasspathResource("/schemas/event-envelope-schema.json"), InputFormat.JSON);
        for (EventType eventType : EventType.values()) {
            String path = "/schemas/metadata/" + eventType.wireValue() + ".json";
            metadataSchemas.put(eventType, registry.getSchema(readClasspathResource(path), InputFormat.JSON));
        }
    }

    @Override
    public EnvelopeValidationResult validate(String rawPayload, Instant receivedAt) {
        JsonNode envelopeNode;
        try {
            envelopeNode = objectMapper.readTree(rawPayload);
        } catch (RuntimeException e) {
            return EnvelopeValidationResult.invalid("payload não é um JSON válido: " + e.getMessage());
        }

        if (!(envelopeNode instanceof ObjectNode objectNode)) {
            return EnvelopeValidationResult.invalid("payload deve ser um objeto JSON");
        }
        objectNode.put(FIELD_RECEIVED_AT, receivedAt.toString());

        List<Error> envelopeErrors = envelopeSchema.validate(
                objectNode, executionContext -> executionContext.executionConfig(
                        config -> config.formatAssertionsEnabled(true)));
        if (!envelopeErrors.isEmpty()) {
            return EnvelopeValidationResult.invalid(joinErrors(envelopeErrors));
        }

        try {
            RawEvent event = toRawEvent(objectNode);
            JsonNode metadataNode = objectNode.get("metadata");
            List<Error> metadataErrors = metadataSchemas.get(event.eventType())
                    .validate(metadataNode, executionContext -> executionContext.executionConfig(
                            config -> config.formatAssertionsEnabled(true)));
            if (!metadataErrors.isEmpty()) {
                return EnvelopeValidationResult.invalid(
                        "metadata inválido para event_type=" + event.eventType().wireValue()
                                + ": " + joinErrors(metadataErrors));
            }
            return EnvelopeValidationResult.valid(event);
        } catch (RuntimeException e) {
            return EnvelopeValidationResult.invalid("envelope com dados malformados: " + e.getMessage());
        }
    }

    private RawEvent toRawEvent(ObjectNode node) {
        EventType eventType = EventType.fromWireValue(node.get("event_type").asString())
                .orElseThrow(() -> new IllegalArgumentException("event_type desconhecido"));
        String mediaRef = node.hasNonNull("media_ref") ? node.get("media_ref").asString() : null;
        return new RawEvent(
                UUID.fromString(node.get("event_id").asString()),
                eventType,
                UUID.fromString(node.get("site_id").asString()),
                UUID.fromString(node.get("camera_id").asString()),
                UUID.fromString(node.get("gateway_id").asString()),
                Instant.parse(node.get("detected_at").asString()),
                Instant.parse(node.get(FIELD_RECEIVED_AT).asString()),
                node.get("confidence").asDouble(),
                objectMapper.writeValueAsString(node.get("metadata")),
                mediaRef,
                node.get("schema_version").asString());
    }

    private static String joinErrors(List<Error> errors) {
        return errors.stream().map(Error::getMessage).collect(Collectors.joining("; "));
    }

    private static String readClasspathResource(String path) {
        try (InputStream inputStream = EventSchemaValidatorAdapter.class.getResourceAsStream(path)) {
            if (inputStream == null) {
                throw new IllegalStateException("Schema não encontrado no classpath: " + path);
            }
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao ler schema " + path, e);
        }
    }
}
