package com.sentinel.eventingestion.infrastructure.web.controller;

import com.sentinel.eventingestion.infrastructure.web.dto.PagedResponse;
import com.sentinel.eventingestion.infrastructure.web.dto.RawEventResponse;
import com.sentinel.eventingestion.infrastructure.web.dto.RejectedEventResponse;

import com.sun.net.httpserver.HttpServer;

import io.jsonwebtoken.Jwts;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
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
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;

/** Cobre os critérios de aceite do piloto descritos em specs/04-event-ingestion-service-spec.md. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@Testcontainers
class EventIngestionAcceptanceTest {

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
    private static String internalQueueUrl;
    private static String deadLetterQueueUrl;
    private static HttpServer cameraStubServer;
    private static final Map<String, String> CAMERA_STUB_RESPONSES = new ConcurrentHashMap<>();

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
        inboundQueueUrl = createQueue("event-ingestion-inbound");
        internalQueueUrl = createQueue("correlation-enrichment-inbound");
        deadLetterQueueUrl = createQueue("event-ingestion-dead-letter");

        registry.add("sentinel.messaging.sqs.region", localstack::getRegion);
        registry.add("sentinel.messaging.sqs.endpoint-override",
                () -> localstack.getEndpointOverride(LocalStackContainer.Service.SQS).toString());
        registry.add("sentinel.messaging.sqs.access-key-id", localstack::getAccessKey);
        registry.add("sentinel.messaging.sqs.secret-access-key", localstack::getSecretKey);
        registry.add("sentinel.messaging.sqs.inbound-queue-url", () -> inboundQueueUrl);
        registry.add("sentinel.messaging.sqs.internal-queue-url", () -> internalQueueUrl);
        registry.add("sentinel.messaging.sqs.dead-letter-queue-url", () -> deadLetterQueueUrl);
        registry.add("sentinel.messaging.sqs.poll-wait-time-seconds", () -> 1);
        registry.add("sentinel.messaging.sqs.poll-max-messages", () -> 10);

        cameraStubServer = HttpServer.create(new InetSocketAddress(0), 0);
        cameraStubServer.createContext("/api/v1/cameras/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String cameraId = path.substring("/api/v1/cameras/".length(), path.length() - "/validate".length());
            String body = CAMERA_STUB_RESPONSES.getOrDefault(cameraId, "{\"valid\":false,\"active\":false}");
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        cameraStubServer.start();
        registry.add("sentinel.integration.camera-management.base-url",
                () -> "http://localhost:" + cameraStubServer.getAddress().getPort());
    }

    @AfterAll
    static void tearDown() {
        if (cameraStubServer != null) {
            cameraStubServer.stop(0);
        }
        if (sqsClient != null) {
            sqsClient.close();
        }
    }

    private static String createQueue(String name) {
        return sqsClient.createQueue(CreateQueueRequest.builder().queueName(name).build()).queueUrl();
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void eventoValidoDeCameraAtivaApareceEmRawEventsEEhRepublicadoNaFilaInterna() {
        UUID cameraId = UUID.randomUUID();
        CAMERA_STUB_RESPONSES.put(cameraId.toString(), "{\"valid\":true,\"active\":true}");
        UUID eventId = UUID.randomUUID();
        UUID siteId = UUID.randomUUID();

        sqsClient.sendMessage(SendMessageRequest.builder()
                .queueUrl(inboundQueueUrl)
                .messageBody(validEnvelopeJson(eventId, siteId, cameraId))
                .build());

        awaitUntil(() -> {
            PagedResponse<RawEventResponse> events = listEvents(siteId);
            assertThat(events.totalElements()).isEqualTo(1);
            assertThat(events.content().get(0).id()).isEqualTo(eventId);
        });

        List<Message> internalMessages = sqsClient.receiveMessage(ReceiveMessageRequest.builder()
                .queueUrl(internalQueueUrl)
                .waitTimeSeconds(5)
                .build()).messages();
        assertThat(internalMessages).hasSize(1);
        assertThat(internalMessages.get(0).body()).contains(eventId.toString());
    }

    @Test
    void eventoComSchemaInvalidoCaiEmRejectedEventsComMotivoClaro() {
        String invalidPayload = "{\"event_type\": \"person.loitering\"}";

        sqsClient.sendMessage(SendMessageRequest.builder().queueUrl(inboundQueueUrl).messageBody(invalidPayload).build());

        awaitUntil(() -> {
            PagedResponse<RejectedEventResponse> rejected = listRejected();
            assertThat(rejected.content())
                    .anySatisfy(r -> assertThat(r.payload()).isEqualTo(invalidPayload));
        });
    }

    @Test
    void eventoDeCameraInexistenteEhRejeitado() {
        UUID cameraId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();
        UUID siteId = UUID.randomUUID();

        sqsClient.sendMessage(SendMessageRequest.builder()
                .queueUrl(inboundQueueUrl)
                .messageBody(validEnvelopeJson(eventId, siteId, cameraId))
                .build());

        awaitUntil(() -> {
            PagedResponse<RejectedEventResponse> rejected = listRejected();
            assertThat(rejected.content())
                    .anySatisfy(r -> assertThat(r.reason()).contains(cameraId.toString()));
        });
    }

    @Test
    void leituraSemTokenEhRejeitada() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/v1/events", String.class);

        assertThat(response.getStatusCode()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    /** Reprocessamento via SQS é assíncrono (poller em virtual thread) — tenta até {@code timeout} antes de falhar. */
    private static void awaitUntil(Runnable assertion) {
        Instant deadline = Instant.now().plusSeconds(15);
        AssertionError lastFailure = null;
        while (Instant.now().isBefore(deadline)) {
            try {
                assertion.run();
                return;
            } catch (AssertionError e) {
                lastFailure = e;
                sleepQuietly(Duration.ofMillis(300));
            }
        }
        throw lastFailure;
    }

    private static void sleepQuietly(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private PagedResponse<RawEventResponse> listEvents(UUID siteId) {
        HttpEntity<Void> request = authenticatedRequest();
        ResponseEntity<PagedResponse<RawEventResponse>> response = restTemplate.exchange(
                "/api/v1/events?site_id=" + siteId, HttpMethod.GET, request,
                new ParameterizedTypeReference<PagedResponse<RawEventResponse>>() {
                });
        return response.getBody();
    }

    private PagedResponse<RejectedEventResponse> listRejected() {
        HttpEntity<Void> request = authenticatedRequest();
        ResponseEntity<PagedResponse<RejectedEventResponse>> response = restTemplate.exchange(
                "/api/v1/events/rejected", HttpMethod.GET, request,
                new ParameterizedTypeReference<PagedResponse<RejectedEventResponse>>() {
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
                .claim("role", "VISUALIZADOR")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(300)))
                .signWith(keyPair.getPrivate(), Jwts.SIG.RS256)
                .compact();
    }

    private static String validEnvelopeJson(UUID eventId, UUID siteId, UUID cameraId) {
        Instant detectedAt = Instant.now();
        return """
                {
                  "schema_version": "1.0",
                  "event_id": "%s",
                  "event_type": "person.loitering",
                  "site_id": "%s",
                  "camera_id": "%s",
                  "gateway_id": "%s",
                  "detected_at": "%s",
                  "confidence": 0.92,
                  "metadata": {"duration_seconds": 45},
                  "media_ref": null
                }
                """.formatted(eventId, siteId, cameraId, UUID.randomUUID(), detectedAt);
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
