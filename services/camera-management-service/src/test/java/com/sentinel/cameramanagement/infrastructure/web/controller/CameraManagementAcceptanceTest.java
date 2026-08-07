package com.sentinel.cameramanagement.infrastructure.web.controller;

import com.sentinel.cameramanagement.infrastructure.web.dto.CameraResponse;
import com.sentinel.cameramanagement.infrastructure.web.dto.CameraStatusChangeResponse;
import com.sentinel.cameramanagement.infrastructure.web.dto.CameraValidationResponse;
import com.sentinel.cameramanagement.infrastructure.web.dto.CreateCameraRequest;
import com.sentinel.cameramanagement.infrastructure.web.dto.CreateGatewayRequest;
import com.sentinel.cameramanagement.infrastructure.web.dto.CreateSiteRequest;
import com.sentinel.cameramanagement.infrastructure.web.dto.GatewayResponse;
import com.sentinel.cameramanagement.infrastructure.web.dto.PagedResponse;
import com.sentinel.cameramanagement.infrastructure.web.dto.SiteResponse;
import com.sentinel.cameramanagement.infrastructure.web.dto.UpdateCameraStatusRequest;
import com.sentinel.cameramanagement.domain.model.CameraStatus;

import io.jsonwebtoken.Jwts;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Cobre os critérios de aceite do piloto descritos em specs/02-camera-management-service-spec.md. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@Testcontainers
class CameraManagementAcceptanceTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @TempDir
    static Path tempKeysDir;

    private static KeyPair keyPair;
    private static final UUID TENANT_ID = UUID.randomUUID();

    @DynamicPropertySource
    static void overrideProperties(DynamicPropertyRegistry registry) throws NoSuchAlgorithmException, IOException {
        keyPair = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        Path publicKeyFile = tempKeysDir.resolve("auth-public-test.pem");
        Files.writeString(publicKeyFile, toPem(keyPair.getPublic().getEncoded()));
        registry.add("sentinel.security.jwt.public-key-path", () -> publicKeyFile.toString());
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void cadastraSiteCameraEGatewayDoPilotoViaApi() {
        SiteResponse site = createSite("Agência Piloto", "Rua Um, 100");
        assertThat(site.id()).isNotNull();

        CameraResponse camera1 = createCamera(site.id(), "VIP 3230", "rtsp://192.168.0.10/stream");
        CameraResponse camera2 = createCamera(site.id(), "VIP 3240", "rtsp://192.168.0.11/stream");
        assertThat(camera1.status().name()).isEqualTo("ATIVA");

        ResponseEntity<PagedResponse<CameraResponse>> camerasResponse = restTemplate.exchange(
                "/api/v1/sites/" + site.id() + "/cameras", HttpMethod.GET, null,
                new org.springframework.core.ParameterizedTypeReference<PagedResponse<CameraResponse>>() {
                });
        assertThat(camerasResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(camerasResponse.getBody().totalElements()).isEqualTo(2);

        GatewayResponse gateway = createGateway(site.id(), "yolox-1.2.0", Set.of(camera1.id(), camera2.id()));
        assertThat(gateway.cameraIds()).containsExactlyInAnyOrder(camera1.id(), camera2.id());
    }

    @Test
    void endpointDeValidacaoUsadoPeloEventIngestionService() {
        SiteResponse site = createSite("Agência Validação", "Rua Dois, 200");
        CameraResponse camera = createCamera(site.id(), "VIP 3230", "rtsp://192.168.0.20/stream");

        ResponseEntity<CameraValidationResponse> valid = restTemplate.getForEntity(
                "/api/v1/cameras/" + camera.id() + "/validate", CameraValidationResponse.class);
        assertThat(valid.getBody().valid()).isTrue();
        assertThat(valid.getBody().active()).isTrue();

        ResponseEntity<CameraValidationResponse> unknown = restTemplate.getForEntity(
                "/api/v1/cameras/" + UUID.randomUUID() + "/validate", CameraValidationResponse.class);
        assertThat(unknown.getBody().valid()).isFalse();
        assertThat(unknown.getBody().active()).isFalse();
    }

    @Test
    void validacaoRespondeAbaixoDe100msConformeRnf01() {
        SiteResponse site = createSite("Agência Performance", "Rua Três, 300");
        CameraResponse camera = createCamera(site.id(), "VIP 3230", "rtsp://192.168.0.30/stream");

        // Primeira chamada aquece o pool de conexões/JIT antes de medir.
        restTemplate.getForEntity("/api/v1/cameras/" + camera.id() + "/validate", CameraValidationResponse.class);

        Instant start = Instant.now();
        ResponseEntity<CameraValidationResponse> response = restTemplate.getForEntity(
                "/api/v1/cameras/" + camera.id() + "/validate", CameraValidationResponse.class);
        Duration elapsed = Duration.between(start, Instant.now());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(elapsed).isLessThan(Duration.ofMillis(100));
    }

    @Test
    void mudancaDeStatusDeCameraRegistraHistoricoRf05() {
        SiteResponse site = createSite("Agência Histórico", "Rua Quatro, 400");
        CameraResponse camera = createCamera(site.id(), "VIP 3230", "rtsp://192.168.0.40/stream");

        HttpEntity<UpdateCameraStatusRequest> request =
                authenticatedRequest(new UpdateCameraStatusRequest(CameraStatus.MANUTENCAO), adminToken());
        ResponseEntity<CameraResponse> statusResponse = restTemplate.exchange(
                "/api/v1/cameras/" + camera.id() + "/status", HttpMethod.PATCH, request, CameraResponse.class);
        assertThat(statusResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(statusResponse.getBody().status().name()).isEqualTo("MANUTENCAO");

        ResponseEntity<PagedResponse<CameraStatusChangeResponse>> history = restTemplate.exchange(
                "/api/v1/cameras/" + camera.id() + "/status-history", HttpMethod.GET, null,
                new org.springframework.core.ParameterizedTypeReference<PagedResponse<CameraStatusChangeResponse>>() {
                });
        assertThat(history.getBody().totalElements()).isEqualTo(1);
        assertThat(history.getBody().content().get(0).previousStatus().name()).isEqualTo("ATIVA");
        assertThat(history.getBody().content().get(0).newStatus().name()).isEqualTo("MANUTENCAO");
    }

    @Test
    void escritaSemTokenERejeitada() {
        ResponseEntity<String> response = restTemplate.postForEntity(
                "/api/v1/sites", new CreateSiteRequest("Sem Token", null), String.class);

        assertThat(response.getStatusCode()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    @Test
    void escritaComRoleVisualizadorEhRejeitada() {
        HttpEntity<CreateSiteRequest> request = authenticatedRequest(
                new CreateSiteRequest("Sem Permissão", null), tokenWithRole("VISUALIZADOR"));

        ResponseEntity<String> response = restTemplate.postForEntity("/api/v1/sites", request, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void leituraNaoExigeToken() {
        ResponseEntity<PagedResponse<SiteResponse>> response = restTemplate.exchange(
                "/api/v1/sites", HttpMethod.GET, null,
                new org.springframework.core.ParameterizedTypeReference<PagedResponse<SiteResponse>>() {
                });

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    private SiteResponse createSite(String name, String address) {
        HttpEntity<CreateSiteRequest> request = authenticatedRequest(new CreateSiteRequest(name, address), adminToken());
        ResponseEntity<SiteResponse> response = restTemplate.postForEntity("/api/v1/sites", request, SiteResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return response.getBody();
    }

    private CameraResponse createCamera(UUID siteId, String model, String rtspUrl) {
        HttpEntity<CreateCameraRequest> request = authenticatedRequest(
                new CreateCameraRequest(siteId, model, rtspUrl, null), adminToken());
        ResponseEntity<CameraResponse> response = restTemplate.postForEntity("/api/v1/cameras", request, CameraResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return response.getBody();
    }

    private GatewayResponse createGateway(UUID siteId, String modelVersion, Set<UUID> cameraIds) {
        HttpEntity<CreateGatewayRequest> request = authenticatedRequest(
                new CreateGatewayRequest(siteId, modelVersion, cameraIds), adminToken());
        ResponseEntity<GatewayResponse> response = restTemplate.postForEntity("/api/v1/gateways", request, GatewayResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return response.getBody();
    }

    private <T> HttpEntity<T> authenticatedRequest(T body, String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        return new HttpEntity<>(body, headers);
    }

    private static String adminToken() {
        return tokenWithRole("ADMIN");
    }

    private static String tokenWithRole(String role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(UUID.randomUUID().toString())
                .claim("role", role)
                .claim("tenant_id", TENANT_ID.toString())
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
