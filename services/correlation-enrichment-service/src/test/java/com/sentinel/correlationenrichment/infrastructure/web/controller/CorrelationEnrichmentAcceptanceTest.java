package com.sentinel.correlationenrichment.infrastructure.web.controller;

import com.sentinel.correlationenrichment.infrastructure.web.dto.IncidentDetailResponse;
import com.sentinel.correlationenrichment.infrastructure.web.dto.IncidentResponse;
import com.sentinel.correlationenrichment.infrastructure.web.dto.PagedResponse;
import com.sentinel.correlationenrichment.infrastructure.web.dto.RuleConfigResponse;

import io.jsonwebtoken.Jwts;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.localstack.LocalStackContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.CreateQueueRequest;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.PurgeQueueRequest;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Cobre os critérios de aceite do piloto descritos em specs/06-correlation-enrichment-service-spec.md. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@Testcontainers
class CorrelationEnrichmentAcceptanceTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Container
    static LocalStackContainer localstack = new LocalStackContainer(DockerImageName.parse("localstack/localstack:4"))
            .withServices(LocalStackContainer.Service.SQS);

    @TempDir
    static Path tempDir;

    private static KeyPair keyPair;
    private static SqsClient sqsClient;
    private static String inboundQueueUrl;
    private static String outboundQueueUrl;

    @DynamicPropertySource
    static void overrideProperties(DynamicPropertyRegistry registry) throws Exception {
        keyPair = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        Path publicKeyFile = tempDir.resolve("auth-public-test.pem");
        Files.writeString(publicKeyFile, toPem(keyPair.getPublic().getEncoded()));
        registry.add("sentinel.security.jwt.public-key-path", () -> publicKeyFile.toString());

        sqsClient = SqsClient.builder()
                .endpointOverride(localstack.getEndpointOverride(LocalStackContainer.Service.SQS))
                .region(Region.of(localstack.getRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(localstack.getAccessKey(), localstack.getSecretKey())))
                .build();
        inboundQueueUrl = createQueue("correlation-enrichment-inbound");
        outboundQueueUrl = createQueue("alerting-inbound");

        registry.add("sentinel.messaging.sqs.region", localstack::getRegion);
        registry.add("sentinel.messaging.sqs.endpoint-override",
                () -> localstack.getEndpointOverride(LocalStackContainer.Service.SQS).toString());
        registry.add("sentinel.messaging.sqs.access-key-id", localstack::getAccessKey);
        registry.add("sentinel.messaging.sqs.secret-access-key", localstack::getSecretKey);
        registry.add("sentinel.messaging.sqs.inbound-queue-url", () -> inboundQueueUrl);
        registry.add("sentinel.messaging.sqs.outbound-queue-url", () -> outboundQueueUrl);
        registry.add("sentinel.messaging.sqs.poll-wait-time-seconds", () -> 1);
        registry.add("sentinel.messaging.sqs.poll-max-messages", () -> 10);
        registry.add("sentinel.correlation.maintenance.check-interval", () -> "5s");
    }

    @AfterAll
    static void tearDown() {
        if (sqsClient != null) {
            sqsClient.close();
        }
    }

    private static String createQueue(String name) {
        return sqsClient.createQueue(CreateQueueRequest.builder().queueName(name).build()).queueUrl();
    }

    @Autowired
    private TestRestTemplate restTemplate;

    /** Testes rodam em ordem não garantida e compartilham as filas (containers são estáticos) — isola a fila de saída entre eles. */
    @BeforeEach
    void purgeOutboundQueue() {
        sqsClient.purgeQueue(PurgeQueueRequest.builder().queueUrl(outboundQueueUrl).build());
    }

    @Test
    void sequenciaDeDeteccoesDoMesmoObjetoAbandonadoViraUmIncidenteEGeraAlertaAoUltrapassarLimiar() {
        UUID siteId = UUID.randomUUID();
        UUID cameraId = UUID.randomUUID();
        Instant base = Instant.now();

        UUID event1 = sendEvent("object.abandoned", siteId, cameraId, base, "stationary_seconds", 10);
        UUID event2 = sendEvent("object.abandoned", siteId, cameraId, base.plusSeconds(15), "stationary_seconds", 70);
        UUID event3 = sendEvent("object.abandoned", siteId, cameraId, base.plusSeconds(29), "stationary_seconds", 130);

        awaitUntil(() -> {
            PagedResponse<IncidentResponse> incidents = listIncidents(siteId);
            assertThat(incidents.totalElements()).isEqualTo(1);
            assertThat(incidents.content().get(0).eventCount()).isEqualTo(3);
            assertThat(incidents.content().get(0).alertedAt()).isNotNull();
        });

        UUID incidentId = listIncidents(siteId).content().get(0).id();
        IncidentDetailResponse detail = getIncident(incidentId);
        assertThat(detail.eventIds()).containsExactlyInAnyOrder(event1, event2, event3);

        List<Message> alertMessages = sqsClient.receiveMessage(ReceiveMessageRequest.builder()
                .queueUrl(outboundQueueUrl)
                .waitTimeSeconds(5)
                .build()).messages();
        assertThat(alertMessages).hasSize(1);
        assertThat(alertMessages.get(0).body()).contains(incidentId.toString());
    }

    @Test
    void ajusteDeLimiarViaApiMudaComportamentoSemRedeployDaMesmaRegra() {
        UUID siteId = UUID.randomUUID();
        UUID cameraBeforePatch = UUID.randomUUID();

        // limiar padrão de person.loitering exige duration_seconds >= 60 (V1__create_correlation_schema.sql) — 15 não alerta
        sendEvent("person.loitering", siteId, cameraBeforePatch, Instant.now(), "duration_seconds", 15);
        awaitUntil(() -> assertThat(incidentFor(siteId, cameraBeforePatch)).isPresent());
        assertThat(incidentFor(siteId, cameraBeforePatch).orElseThrow().alertedAt()).isNull();

        patchRule("person.loitering", 30, 1, "duration_seconds", 10.0);

        List<RuleConfigResponse> rules = listRules();
        assertThat(rules).hasSize(6);
        RuleConfigResponse patched = rules.stream()
                .filter(r -> r.eventType().equals("person.loitering"))
                .findFirst()
                .orElseThrow();
        assertThat(patched.metadataMinValue()).isEqualTo(10.0);

        UUID cameraAfterPatch = UUID.randomUUID();
        sendEvent("person.loitering", siteId, cameraAfterPatch, Instant.now(), "duration_seconds", 15);

        awaitUntil(() -> assertThat(incidentFor(siteId, cameraAfterPatch).orElseThrow().alertedAt()).isNotNull());
    }

    @Test
    void leituraSemTokenEhRejeitada() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/v1/incidents", String.class);

        assertThat(response.getStatusCode()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    private java.util.Optional<IncidentResponse> incidentFor(UUID siteId, UUID cameraId) {
        return listIncidents(siteId).content().stream().filter(i -> i.cameraId().equals(cameraId)).findFirst();
    }

    private static void awaitUntil(Runnable assertion) {
        Instant deadline = Instant.now().plusSeconds(15);
        Throwable lastFailure = null;
        while (Instant.now().isBefore(deadline)) {
            try {
                assertion.run();
                return;
            } catch (AssertionError | RuntimeException e) {
                lastFailure = e;
                sleepQuietly(Duration.ofMillis(300));
            }
        }
        if (lastFailure instanceof RuntimeException re) {
            throw re;
        }
        throw (AssertionError) lastFailure;
    }

    private static void sleepQuietly(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private PagedResponse<IncidentResponse> listIncidents(UUID siteId) {
        HttpEntity<Void> request = authenticatedRequest();
        ResponseEntity<PagedResponse<IncidentResponse>> response = restTemplate.exchange(
                "/api/v1/incidents?site_id=" + siteId, HttpMethod.GET, request,
                new ParameterizedTypeReference<PagedResponse<IncidentResponse>>() {
                });
        return response.getBody();
    }

    private IncidentDetailResponse getIncident(UUID id) {
        HttpEntity<Void> request = authenticatedRequest();
        ResponseEntity<IncidentDetailResponse> response = restTemplate.exchange(
                "/api/v1/incidents/" + id, HttpMethod.GET, request, IncidentDetailResponse.class);
        return response.getBody();
    }

    private void patchRule(String eventType, long dedupWindowSeconds, int minEventCount, String metadataField, Double metadataMinValue) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token());
        headers.setContentType(MediaType.APPLICATION_JSON);
        String body = """
                {"dedupWindowSeconds": %d, "minEventCount": %d, "metadataField": "%s", "metadataMinValue": %s}
                """.formatted(dedupWindowSeconds, minEventCount, metadataField, metadataMinValue);
        ResponseEntity<String> response = restTemplate.exchange(
                "/api/v1/rules/" + eventType, HttpMethod.PATCH, new HttpEntity<>(body, headers), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    private List<RuleConfigResponse> listRules() {
        HttpEntity<Void> request = authenticatedRequest();
        ResponseEntity<List<RuleConfigResponse>> response = restTemplate.exchange(
                "/api/v1/rules", HttpMethod.GET, request, new ParameterizedTypeReference<List<RuleConfigResponse>>() {
                });
        return response.getBody();
    }

    private HttpEntity<Void> authenticatedRequest() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token());
        return new HttpEntity<>(headers);
    }

    private static String token() {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(UUID.randomUUID().toString())
                .claim("role", "ADMIN")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(300)))
                .signWith(keyPair.getPrivate(), Jwts.SIG.RS256)
                .compact();
    }

    private UUID sendEvent(String eventType, UUID siteId, UUID cameraId, Instant detectedAt, String metadataField, int metadataValue) {
        UUID eventId = UUID.randomUUID();
        String body = """
                {
                  "schema_version": "1.0",
                  "event_id": "%s",
                  "event_type": "%s",
                  "site_id": "%s",
                  "camera_id": "%s",
                  "gateway_id": "%s",
                  "detected_at": "%s",
                  "confidence": 1.0,
                  "metadata": {"%s": %d},
                  "media_ref": null
                }
                """.formatted(eventId, eventType, siteId, cameraId, UUID.randomUUID(), detectedAt, metadataField, metadataValue);
        sqsClient.sendMessage(SendMessageRequest.builder().queueUrl(inboundQueueUrl).messageBody(body).build());
        return eventId;
    }

    private static String toPem(byte[] derBytes) {
        String base64 = Base64.getEncoder().encodeToString(derBytes);
        StringBuilder pem = new StringBuilder();
        pem.append("-----BEGIN PUBLIC KEY-----\n");
        for (int i = 0; i < base64.length(); i += 64) {
            pem.append(base64, i, Math.min(i + 64, base64.length())).append('\n');
        }
        pem.append("-----END PUBLIC KEY-----\n");
        return pem.toString();
    }
}
