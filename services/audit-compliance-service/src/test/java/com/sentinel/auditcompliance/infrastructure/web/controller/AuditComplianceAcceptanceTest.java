package com.sentinel.auditcompliance.infrastructure.web.controller;

import com.sentinel.auditcompliance.infrastructure.web.dto.AuditLogEntryResponse;
import com.sentinel.auditcompliance.infrastructure.web.dto.PagedResponse;
import com.sentinel.auditcompliance.infrastructure.web.dto.RetentionPolicyResponse;
import com.sentinel.auditcompliance.infrastructure.web.dto.RetentionReportItemResponse;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import io.jsonwebtoken.Jwts;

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
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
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
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/** Cobre os critérios de aceite do piloto descritos em specs/10-audit-compliance-service-spec.md. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@Testcontainers
class AuditComplianceAcceptanceTest {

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
    private static HttpServer mediaStub;
    private static HttpServer eventIngestionStub;
    private static final AtomicInteger MEDIA_PURGED = new AtomicInteger(4);
    private static final AtomicInteger RAW_EVENT_PURGED = new AtomicInteger(2);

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
        inboundQueueUrl = sqsClient.createQueue(
                CreateQueueRequest.builder().queueName("audit-inbound").build()).queueUrl();

        registry.add("sentinel.messaging.sqs.region", localstack::getRegion);
        registry.add("sentinel.messaging.sqs.endpoint-override",
                () -> localstack.getEndpointOverride(LocalStackContainer.Service.SQS).toString());
        registry.add("sentinel.messaging.sqs.access-key-id", localstack::getAccessKey);
        registry.add("sentinel.messaging.sqs.secret-access-key", localstack::getSecretKey);
        registry.add("sentinel.messaging.sqs.inbound-queue-url", () -> inboundQueueUrl);
        registry.add("sentinel.messaging.sqs.poll-wait-time-seconds", () -> 1);
        registry.add("sentinel.messaging.sqs.poll-max-messages", () -> 10);

        mediaStub = startRetentionStub("/api/v1/media/retention-inventory", "/api/v1/media/retention", 20L,
                "2026-01-01T00:00:00Z", MEDIA_PURGED);
        eventIngestionStub = startRetentionStub("/api/v1/events/retention-inventory", "/api/v1/events/retention", 9L,
                "2026-02-01T00:00:00Z", RAW_EVENT_PURGED);

        registry.add("sentinel.integration.media-service.base-url",
                () -> "http://localhost:" + mediaStub.getAddress().getPort());
        registry.add("sentinel.integration.media-service.connect-timeout", () -> "2s");
        registry.add("sentinel.integration.media-service.read-timeout", () -> "2s");
        registry.add("sentinel.integration.event-ingestion-service.base-url",
                () -> "http://localhost:" + eventIngestionStub.getAddress().getPort());
        registry.add("sentinel.integration.event-ingestion-service.connect-timeout", () -> "2s");
        registry.add("sentinel.integration.event-ingestion-service.read-timeout", () -> "2s");

        registry.add("sentinel.audit.retention.check-interval", () -> "300");
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void eventosDeAuditoriaPublicadosNaFilaAparecemNaTrilhaFiltravelPorAcao() {
        UUID actorId = UUID.randomUUID();
        publishAuditEvent(actorId, "auth.login", "user", actorId.toString(), null);
        publishAuditEvent(actorId, "camera.registered", "camera", UUID.randomUUID().toString(), "{\"name\":\"cam-1\"}");
        publishAuditEvent(actorId, "media.deleted", "media", UUID.randomUUID().toString(), null);

        awaitUntil(() -> assertThat(searchAuditLog(null, null).totalElements()).isGreaterThanOrEqualTo(3));

        PagedResponse<AuditLogEntryResponse> loginEntries = searchAuditLog(actorId, "auth.login");
        assertThat(loginEntries.totalElements()).isEqualTo(1);
        assertThat(loginEntries.content().get(0).action()).isEqualTo("auth.login");

        assertThat(searchAuditLog(actorId, "camera.registered").totalElements()).isEqualTo(1);
        assertThat(searchAuditLog(actorId, "media.deleted").totalElements()).isEqualTo(1);
    }

    @Test
    void jobDeRetencaoExecutaPurgaERelatorioReflecteOResultado() {
        updateRetentionPolicy("media", 1);
        updateRetentionPolicy("raw_event", 1);

        awaitUntil(() -> {
            List<RetentionReportItemResponse> report = retentionReport();
            RetentionReportItemResponse media = itemFor(report, "media");
            RetentionReportItemResponse rawEvent = itemFor(report, "raw_event");

            assertThat(media.targetAvailable()).isTrue();
            assertThat(media.activeCount()).isEqualTo(20L);
            assertThat(media.lastRunRecordsPurged()).isEqualTo(MEDIA_PURGED.get());

            assertThat(rawEvent.targetAvailable()).isTrue();
            assertThat(rawEvent.activeCount()).isEqualTo(9L);
            assertThat(rawEvent.lastRunRecordsPurged()).isEqualTo(RAW_EVENT_PURGED.get());
        });

        // RNF02: a execução do job fica registrada na própria trilha de auditoria
        awaitUntil(() -> assertThat(searchAuditLog(null, "retention.purge_executed").totalElements())
                .isGreaterThanOrEqualTo(2));
    }

    @Test
    void leituraSemTokenEhRejeitada() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/v1/audit/log", String.class);

        assertThat(response.getStatusCode()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    @Test
    void leituraComRoleNaoAdminEhRejeitada() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token("OPERADOR"));
        ResponseEntity<String> response = restTemplate.exchange(
                "/api/v1/audit/log", HttpMethod.GET, new HttpEntity<>(headers), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    private static RetentionReportItemResponse itemFor(List<RetentionReportItemResponse> report, String resourceType) {
        return report.stream().filter(item -> item.resourceType().equals(resourceType)).findFirst().orElseThrow();
    }

    private void updateRetentionPolicy(String resourceType, int retentionDays) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token("ADMIN"));
        headers.setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"retentionDays\": %d}".formatted(retentionDays);
        ResponseEntity<RetentionPolicyResponse> response = restTemplate.exchange(
                "/api/v1/audit/retention-policies/" + resourceType, HttpMethod.PATCH, new HttpEntity<>(body, headers),
                RetentionPolicyResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    private List<RetentionReportItemResponse> retentionReport() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token("ADMIN"));
        ResponseEntity<List<RetentionReportItemResponse>> response = restTemplate.exchange(
                "/api/v1/audit/retention-report", HttpMethod.GET, new HttpEntity<>(headers),
                new ParameterizedTypeReference<List<RetentionReportItemResponse>>() {
                });
        return response.getBody();
    }

    private PagedResponse<AuditLogEntryResponse> searchAuditLog(UUID actor, String action) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token("ADMIN"));
        StringBuilder uri = new StringBuilder("/api/v1/audit/log?size=50");
        if (actor != null) {
            uri.append("&actor=").append(actor);
        }
        if (action != null) {
            uri.append("&action=").append(action);
        }
        ResponseEntity<PagedResponse<AuditLogEntryResponse>> response = restTemplate.exchange(
                uri.toString(), HttpMethod.GET, new HttpEntity<>(headers),
                new ParameterizedTypeReference<PagedResponse<AuditLogEntryResponse>>() {
                });
        return response.getBody();
    }

    private void publishAuditEvent(UUID actorUserId, String action, String resourceType, String resourceId, String details) {
        String detailsJson = details != null ? details : "null";
        String body = """
                {
                  "actor_user_id": "%s",
                  "action": "%s",
                  "resource_type": "%s",
                  "resource_id": "%s",
                  "details": %s,
                  "occurred_at": "%s"
                }
                """.formatted(actorUserId, action, resourceType, resourceId, detailsJson, Instant.now());
        sqsClient.sendMessage(SendMessageRequest.builder().queueUrl(inboundQueueUrl).messageBody(body).build());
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

    private static String token(String role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(UUID.randomUUID().toString())
                .claim("role", role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(300)))
                .signWith(keyPair.getPrivate(), Jwts.SIG.RS256)
                .compact();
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

    /**
     * Simula o contrato de retenção em lote definido nesta sessão para
     * media-service/event-ingestion-service (RF03/RF04) — nenhum dos dois
     * serviços implementa esses endpoints de fato ainda (ver
     * specs/progress.md, Bloqueios conhecidos).
     */
    private static HttpServer startRetentionStub(
            String inventoryPath, String purgePath, long inventoryCount, String oldestOccurredAt, AtomicInteger purgedCount)
            throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext(inventoryPath, exchange -> {
            String body = "{\"count\":%d,\"oldestOccurredAt\":\"%s\"}".formatted(inventoryCount, oldestOccurredAt);
            respondJson(exchange, 200, body.getBytes(StandardCharsets.UTF_8));
        });
        server.createContext(purgePath, exchange -> {
            String body = "{\"deleted\":%d}".formatted(purgedCount.get());
            respondJson(exchange, 200, body.getBytes(StandardCharsets.UTF_8));
        });
        server.start();
        return server;
    }

    private static void respondJson(HttpExchange exchange, int status, byte[] body) throws IOException {
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(body);
        }
    }
}
