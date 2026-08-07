package com.sentinel.alerting.infrastructure.web.controller;

import com.sentinel.alerting.infrastructure.web.dto.AlertResponse;
import com.sentinel.alerting.infrastructure.web.dto.NotificationRuleResponse;
import com.sentinel.alerting.infrastructure.web.dto.PagedResponse;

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

/** Cobre os critérios de aceite do piloto descritos em specs/07-alerting-service-spec.md. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@Testcontainers
class AlertingAcceptanceTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Container
    static LocalStackContainer localstack = new LocalStackContainer(DockerImageName.parse("localstack/localstack:4"))
            .withServices(LocalStackContainer.Service.SQS, LocalStackContainer.Service.SNS);

    @TempDir
    static Path tempDir;

    private static KeyPair keyPair;
    private static SqsClient sqsClient;
    private static String inboundQueueUrl;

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
        inboundQueueUrl = createQueue("alerting-inbound");
        String deadLetterQueueUrl = createQueue("alerting-dead-letter");

        registry.add("sentinel.messaging.sqs.region", localstack::getRegion);
        registry.add("sentinel.messaging.sqs.endpoint-override",
                () -> localstack.getEndpointOverride(LocalStackContainer.Service.SQS).toString());
        registry.add("sentinel.messaging.sqs.access-key-id", localstack::getAccessKey);
        registry.add("sentinel.messaging.sqs.secret-access-key", localstack::getSecretKey);
        registry.add("sentinel.messaging.sqs.inbound-queue-url", () -> inboundQueueUrl);
        registry.add("sentinel.messaging.sqs.dead-letter-queue-url", () -> deadLetterQueueUrl);
        registry.add("sentinel.messaging.sqs.poll-wait-time-seconds", () -> 1);
        registry.add("sentinel.messaging.sqs.poll-max-messages", () -> 10);

        registry.add("sentinel.messaging.sns.region", localstack::getRegion);
        registry.add("sentinel.messaging.sns.endpoint-override",
                () -> localstack.getEndpointOverride(LocalStackContainer.Service.SNS).toString());
        registry.add("sentinel.messaging.sns.access-key-id", localstack::getAccessKey);
        registry.add("sentinel.messaging.sns.secret-access-key", localstack::getSecretKey);
        registry.add("sentinel.messaging.sns.topic-name-prefix", () -> "sentinel-alert-email-test-");

        registry.add("sentinel.alerting.retry.max-attempts", () -> 2);
        registry.add("sentinel.alerting.retry.initial-backoff", () -> "50ms");
    }

    private static String createQueue(String name) {
        return sqsClient.createQueue(CreateQueueRequest.builder().queueName(name).build()).queueUrl();
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void incidenteAlertavelGeraAlertaEnviadoEHistoricoConsultavel() {
        UUID siteId = UUID.randomUUID();
        String recipient = "ops-" + UUID.randomUUID() + "@example.com";
        createRule(siteId, "object.abandoned", recipient);

        UUID incidentId = sendIncident(siteId, "object.abandoned");

        awaitUntil(() -> {
            PagedResponse<AlertResponse> alerts = listAlerts(siteId);
            assertThat(alerts.totalElements()).isEqualTo(1);
            assertThat(alerts.content().get(0).incidentId()).isEqualTo(incidentId);
            assertThat(alerts.content().get(0).status()).isEqualTo("SENT");
            assertThat(alerts.content().get(0).recipient()).isEqualTo(recipient);
        });
    }

    @Test
    void regraCadastradaApareceNaListagemPorSite() {
        UUID siteId = UUID.randomUUID();
        String recipient = "ops-" + UUID.randomUUID() + "@example.com";
        createRule(siteId, "queue.detected", recipient);

        List<NotificationRuleResponse> rules = listNotificationRules(siteId);

        assertThat(rules).hasSize(1);
        assertThat(rules.get(0).incidentType()).isEqualTo("queue.detected");
        assertThat(rules.get(0).recipients()).containsExactly(recipient);
    }

    @Test
    void alertaReconhecidoReflenteNoHistorico() {
        UUID siteId = UUID.randomUUID();
        String recipient = "ops-" + UUID.randomUUID() + "@example.com";
        createRule(siteId, "person.loitering", recipient);
        sendIncident(siteId, "person.loitering");

        UUID alertId = awaitAlertId(siteId);

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token());
        ResponseEntity<AlertResponse> response = restTemplate.exchange(
                "/api/v1/alerts/" + alertId + "/acknowledge", HttpMethod.PATCH, new HttpEntity<>(headers), AlertResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().acknowledgedAt()).isNotNull();

        awaitUntil(() -> assertThat(findAlert(siteId, alertId).acknowledgedAt()).isNotNull());
    }

    @Test
    void incidenteSemRegraConfiguradaNaoGeraAlerta() {
        UUID siteId = UUID.randomUUID();
        sendIncident(siteId, "queue.detected");

        // dá tempo para o consumidor processar (e não gerar nada) antes de checar
        sleepQuietly(Duration.ofSeconds(2));
        assertThat(listAlerts(siteId).totalElements()).isZero();
    }

    @Test
    void leituraSemTokenEhRejeitada() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/v1/alerts", String.class);

        assertThat(response.getStatusCode()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    private UUID awaitAlertId(UUID siteId) {
        Instant deadline = Instant.now().plusSeconds(15);
        while (Instant.now().isBefore(deadline)) {
            PagedResponse<AlertResponse> alerts = listAlerts(siteId);
            if (!alerts.content().isEmpty()) {
                return alerts.content().get(0).id();
            }
            sleepQuietly(Duration.ofMillis(300));
        }
        throw new AssertionError("Nenhum alerta encontrado para site " + siteId + " dentro do prazo");
    }

    private AlertResponse findAlert(UUID siteId, UUID alertId) {
        return listAlerts(siteId).content().stream()
                .filter(a -> a.id().equals(alertId))
                .findFirst()
                .orElseThrow();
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

    private PagedResponse<AlertResponse> listAlerts(UUID siteId) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token());
        ResponseEntity<PagedResponse<AlertResponse>> response = restTemplate.exchange(
                "/api/v1/alerts?site_id=" + siteId, HttpMethod.GET, new HttpEntity<>(headers),
                new ParameterizedTypeReference<PagedResponse<AlertResponse>>() {
                });
        return response.getBody();
    }

    private List<NotificationRuleResponse> listNotificationRules(UUID siteId) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token());
        ResponseEntity<List<NotificationRuleResponse>> response = restTemplate.exchange(
                "/api/v1/notification-rules?site_id=" + siteId, HttpMethod.GET, new HttpEntity<>(headers),
                new ParameterizedTypeReference<List<NotificationRuleResponse>>() {
                });
        return response.getBody();
    }

    private void createRule(UUID siteId, String incidentType, String recipient) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token());
        headers.setContentType(MediaType.APPLICATION_JSON);
        String body = """
                {"siteId": "%s", "incidentType": "%s", "channel": "email", "recipients": ["%s"]}
                """.formatted(siteId, incidentType, recipient);
        ResponseEntity<NotificationRuleResponse> response = restTemplate.exchange(
                "/api/v1/notification-rules", HttpMethod.POST, new HttpEntity<>(body, headers), NotificationRuleResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    private UUID sendIncident(UUID siteId, String incidentType) {
        UUID incidentId = UUID.randomUUID();
        Instant now = Instant.now();
        String body = """
                {
                  "incident_id": "%s",
                  "incident_type": "%s",
                  "site_id": "%s",
                  "camera_id": "%s",
                  "first_event_at": "%s",
                  "last_event_at": "%s",
                  "event_count": 3,
                  "metadata": {"stationary_seconds": 130}
                }
                """.formatted(incidentId, incidentType, siteId, UUID.randomUUID(), now, now);
        sqsClient.sendMessage(SendMessageRequest.builder().queueUrl(inboundQueueUrl).messageBody(body).build());
        return incidentId;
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
