package com.sentinel.devicefleet.infrastructure.web.controller;

import com.sentinel.devicefleet.application.port.out.IotCommandPublisherPort;
import com.sentinel.devicefleet.application.port.out.IotDeviceRegistryPort;
import com.sentinel.devicefleet.application.port.out.IotProvisioningResult;
import com.sentinel.devicefleet.infrastructure.web.dto.CreateModelRolloutRequest;
import com.sentinel.devicefleet.infrastructure.web.dto.FleetStatusResponse;
import com.sentinel.devicefleet.infrastructure.web.dto.GatewayProvisionResponse;
import com.sentinel.devicefleet.infrastructure.web.dto.GatewayTelemetryResponse;
import com.sentinel.devicefleet.infrastructure.web.dto.ModelRolloutResponse;

import com.sun.net.httpserver.HttpServer;

import io.jsonwebtoken.Jwts;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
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
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Cobre os critérios de aceite do piloto descritos em specs/03-device-fleet-service-spec.md.
 * O LocalStack community não oferece os serviços {@code iot}/{@code iotdata} (Pro-only,
 * confirmado nesta sessão) — {@link IotDeviceRegistryPort} e {@link IotCommandPublisherPort}
 * são substituídos por fakes via {@link FakeIotConfig} nestes testes; a integração real com a
 * AWS IoT Device Management não é exercitada por teste automatizado (mesma limitação já
 * registrada para o edge-agent quanto a hardware/rede físicos).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@Testcontainers
class DeviceFleetAcceptanceTest {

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
    private static String telemetryQueueUrl;
    private static String rolloutAckQueueUrl;
    private static String alertingQueueUrl;
    private static HttpServer cameraManagementStub;
    private static final Map<String, String> GATEWAY_SITE_BY_ID = new ConcurrentHashMap<>();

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
        telemetryQueueUrl = createQueue("device-fleet-telemetry-inbound");
        rolloutAckQueueUrl = createQueue("device-fleet-rollout-ack-inbound");
        alertingQueueUrl = createQueue("alerting-inbound");

        registry.add("sentinel.messaging.sqs.region", localstack::getRegion);
        registry.add("sentinel.messaging.sqs.endpoint-override",
                () -> localstack.getEndpointOverride(LocalStackContainer.Service.SQS).toString());
        registry.add("sentinel.messaging.sqs.access-key-id", localstack::getAccessKey);
        registry.add("sentinel.messaging.sqs.secret-access-key", localstack::getSecretKey);
        registry.add("sentinel.messaging.sqs.telemetry-inbound-queue-url", () -> telemetryQueueUrl);
        registry.add("sentinel.messaging.sqs.rollout-ack-inbound-queue-url", () -> rolloutAckQueueUrl);
        registry.add("sentinel.messaging.sqs.alerting-outbound-queue-url", () -> alertingQueueUrl);
        registry.add("sentinel.messaging.sqs.poll-wait-time-seconds", () -> 1);
        registry.add("sentinel.messaging.sqs.poll-max-messages", () -> 10);

        registry.add("sentinel.aws.iot.region", () -> "us-east-1");
        registry.add("sentinel.aws.iot.policy-name", () -> "sentinel-gateway-policy-test");

        // RF03 (> 5 min = suspeito) e RF05 (limiar configurável) reduzidos para que o teste de
        // offline (critério de aceite: "alerta em até 5 min") seja determinístico sem esperar
        // minutos reais — o mecanismo é o mesmo, só o prazo muda (mesmo precedente do
        // media-service para RF04 de retenção).
        registry.add("sentinel.fleet.heartbeat.delayed-after", () -> "PT2S");
        registry.add("sentinel.fleet.heartbeat.offline-after", () -> "PT4S");
        registry.add("sentinel.fleet.heartbeat.reconcile-interval", () -> "PT0.5S");

        cameraManagementStub = HttpServer.create(new InetSocketAddress(0), 0);
        cameraManagementStub.createContext("/api/v1/gateways/", exchange -> {
            String gatewayId = exchange.getRequestURI().getPath().substring("/api/v1/gateways/".length());
            String siteId = GATEWAY_SITE_BY_ID.get(gatewayId);
            byte[] bytes;
            int status;
            if (siteId == null) {
                bytes = "{}".getBytes(StandardCharsets.UTF_8);
                status = 404;
            } else {
                bytes = ("{\"id\":\"" + gatewayId + "\",\"siteId\":\"" + siteId + "\"}").getBytes(StandardCharsets.UTF_8);
                status = 200;
            }
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        cameraManagementStub.start();
        registry.add("sentinel.integration.camera-management.base-url",
                () -> "http://localhost:" + cameraManagementStub.getAddress().getPort());
    }

    @AfterAll
    static void tearDown() {
        if (cameraManagementStub != null) {
            cameraManagementStub.stop(0);
        }
        if (sqsClient != null) {
            sqsClient.close();
        }
    }

    private static String createQueue(String name) {
        return sqsClient.createQueue(CreateQueueRequest.builder().queueName(name).build()).queueUrl();
    }

    @TestConfiguration
    static class FakeIotConfig {

        @Bean
        @Primary
        IotDeviceRegistryPort fakeIotDeviceRegistryPort() {
            return thingName -> new IotProvisioningResult(
                    thingName,
                    "arn:aws:iot:us-east-1:000000000000:thing/" + thingName,
                    "arn:aws:iot:us-east-1:000000000000:cert/" + UUID.randomUUID(),
                    "-----BEGIN CERTIFICATE-----\nFAKE\n-----END CERTIFICATE-----\n",
                    "-----BEGIN RSA PRIVATE KEY-----\nFAKE\n-----END RSA PRIVATE KEY-----\n",
                    "fake.iot.us-east-1.amazonaws.com");
        }

        @Bean
        @Primary
        IotCommandPublisherPort fakeIotCommandPublisherPort() {
            return (gatewayId, siteId, rolloutId, targetModelVersion) -> { };
        }
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void fluxoCompletoDeProvisionamentoTelemetriaEStatusRf01Rf02Rf03() {
        UUID gatewayId = registerGatewayInCameraManagementStub();

        ResponseEntity<GatewayProvisionResponse> firstProvision = provision(gatewayId, adminToken());
        assertThat(firstProvision.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(firstProvision.getBody().alreadyProvisioned()).isFalse();
        assertThat(firstProvision.getBody().certificatePem()).isNotBlank();
        assertThat(firstProvision.getBody().privateKeyPem()).isNotBlank();

        ResponseEntity<GatewayProvisionResponse> secondProvision = provision(gatewayId, adminToken());
        assertThat(secondProvision.getBody().alreadyProvisioned()).isTrue();
        assertThat(secondProvision.getBody().certificatePem()).isNull();

        sqsClient.sendMessage(SendMessageRequest.builder()
                .queueUrl(telemetryQueueUrl)
                .messageBody(telemetryJson(gatewayId, "12.5", "30.0", "8.2", 2))
                .build());

        awaitUntil(() -> {
            GatewayTelemetryResponse telemetry = telemetry(gatewayId);
            assertThat(telemetry.status()).isEqualTo("ONLINE");
            assertThat(telemetry.recentHeartbeats()).hasSize(1);
            assertThat(telemetry.recentHeartbeats().get(0).camerasConnected()).isEqualTo(2);
        });

        FleetStatusResponse status = fleetStatus();
        assertThat(status.online()).isGreaterThanOrEqualTo(1);
    }

    @Test
    void gatewayQueNuncaEnviaHeartbeatGeraAlertaDeOfflineParaOAlertingServiceRf05() {
        UUID gatewayId = registerGatewayInCameraManagementStub();
        String siteId = GATEWAY_SITE_BY_ID.get(gatewayId.toString());
        provision(gatewayId, adminToken());

        awaitUntil(() -> assertThat(telemetry(gatewayId).status()).isEqualTo("OFFLINE"));

        // Os limiares de RF03/RF05 são reduzidos para todo o teste (thresholds globais via
        // @DynamicPropertySource) — gateways provisionados por outros métodos de teste também
        // ficam offline e geram seu próprio alerta durante a execução da suíte, então a fila
        // pode conter mensagens de outros sites; procura especificamente pela deste teste.
        String alertBody = awaitAlertContaining(siteId);
        assertThat(alertBody).contains("\"incident_type\":\"device.gateway_offline\"");
    }

    @Test
    void rolloutDeModeloEhConfirmadoPeloGatewayRf04Rnf02() {
        UUID gatewayId = registerGatewayInCameraManagementStub();
        provision(gatewayId, adminToken());

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(adminToken());
        headers.setContentType(MediaType.APPLICATION_JSON);
        CreateModelRolloutRequest request = new CreateModelRolloutRequest("yolox-v2", java.util.Set.of(gatewayId));
        ResponseEntity<ModelRolloutResponse> created = restTemplate.exchange(
                "/api/v1/fleet/rollouts", HttpMethod.POST, new HttpEntity<>(request, headers), ModelRolloutResponse.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody().status()).isEqualTo("PENDING");
        assertThat(created.getBody().targets()).hasSize(1);
        assertThat(created.getBody().targets().get(0).status()).isEqualTo("SENT");
        UUID rolloutId = created.getBody().id();

        sqsClient.sendMessage(SendMessageRequest.builder()
                .queueUrl(rolloutAckQueueUrl)
                .messageBody(rolloutAckJson(rolloutId, gatewayId, true, "yolox-v2", null))
                .build());

        awaitUntil(() -> {
            ModelRolloutResponse rollout = getRollout(rolloutId);
            assertThat(rollout.status()).isEqualTo("COMPLETED");
            assertThat(rollout.targets().get(0).status()).isEqualTo("APPLIED");
        });

        awaitUntil(() -> assertThat(telemetry(gatewayId).modelVersion()).isEqualTo("yolox-v2"));
    }

    @Test
    void provisionamentoDeGatewayInexistenteNoCameraManagementEhRejeitadoRf01() {
        UUID unknownGatewayId = UUID.randomUUID();

        ResponseEntity<String> response = provision(unknownGatewayId, adminToken(), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void escritaSemTokenEhRejeitada() {
        ResponseEntity<String> response = restTemplate.postForEntity(
                "/api/v1/fleet/gateways/" + UUID.randomUUID() + "/provision", null, String.class);

        assertThat(response.getStatusCode()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    @Test
    void leituraSemTokenEhRejeitada() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/v1/fleet/status", String.class);

        assertThat(response.getStatusCode()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    private static UUID registerGatewayInCameraManagementStub() {
        UUID gatewayId = UUID.randomUUID();
        GATEWAY_SITE_BY_ID.put(gatewayId.toString(), UUID.randomUUID().toString());
        return gatewayId;
    }

    private ResponseEntity<GatewayProvisionResponse> provision(UUID gatewayId, String token) {
        return provision(gatewayId, token, GatewayProvisionResponse.class);
    }

    private <T> ResponseEntity<T> provision(UUID gatewayId, String token, Class<T> responseType) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return restTemplate.exchange(
                "/api/v1/fleet/gateways/" + gatewayId + "/provision", HttpMethod.POST, new HttpEntity<>(headers), responseType);
    }

    private GatewayTelemetryResponse telemetry(UUID gatewayId) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(adminToken());
        ResponseEntity<GatewayTelemetryResponse> response = restTemplate.exchange(
                "/api/v1/fleet/gateways/" + gatewayId + "/telemetry", HttpMethod.GET, new HttpEntity<>(headers),
                GatewayTelemetryResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody();
    }

    private FleetStatusResponse fleetStatus() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(adminToken());
        ResponseEntity<FleetStatusResponse> response = restTemplate.exchange(
                "/api/v1/fleet/status", HttpMethod.GET, new HttpEntity<>(headers), FleetStatusResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody();
    }

    private ModelRolloutResponse getRollout(UUID rolloutId) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(adminToken());
        ResponseEntity<ModelRolloutResponse> response = restTemplate.exchange(
                "/api/v1/fleet/rollouts/" + rolloutId, HttpMethod.GET, new HttpEntity<>(headers), ModelRolloutResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody();
    }

    private static String awaitAlertContaining(String needle) {
        Instant deadline = Instant.now().plusSeconds(15);
        while (Instant.now().isBefore(deadline)) {
            List<Message> messages = sqsClient.receiveMessage(ReceiveMessageRequest.builder()
                    .queueUrl(alertingQueueUrl)
                    .waitTimeSeconds(2)
                    .maxNumberOfMessages(10)
                    .build()).messages();
            for (Message message : messages) {
                if (message.body().contains(needle)) {
                    return message.body();
                }
            }
        }
        throw new AssertionError("Nenhum alerta contendo '" + needle + "' encontrado dentro do prazo");
    }

    private static void awaitUntil(Runnable assertion) {
        Instant deadline = Instant.now().plusSeconds(15);
        AssertionError lastFailure = null;
        while (Instant.now().isBefore(deadline)) {
            try {
                assertion.run();
                return;
            } catch (AssertionError e) {
                lastFailure = e;
                sleepQuietly(Duration.ofMillis(200));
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

    private static String telemetryJson(UUID gatewayId, String cpuPct, String gpuPct, String fps, int camerasConnected) {
        return """
                {"gateway_id": "%s", "cpu_pct": %s, "gpu_pct": %s, "fps": %s, "cameras_connected": %d, "timestamp": "%s"}
                """.formatted(gatewayId, cpuPct, gpuPct, fps, camerasConnected, Instant.now());
    }

    private static String rolloutAckJson(UUID rolloutId, UUID gatewayId, boolean applied, String appliedModelVersion, String failureReason) {
        String status = applied ? "applied" : "failed";
        return """
                {"rollout_id": "%s", "gateway_id": "%s", "status": "%s", "applied_model_version": %s, "failure_reason": %s, "confirmed_at": "%s"}
                """.formatted(
                rolloutId, gatewayId, status,
                appliedModelVersion == null ? "null" : "\"" + appliedModelVersion + "\"",
                failureReason == null ? "null" : "\"" + failureReason + "\"",
                Instant.now());
    }

    private static String adminToken() {
        return tokenWithRole("ADMIN");
    }

    private static String tokenWithRole(String role) {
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
}
