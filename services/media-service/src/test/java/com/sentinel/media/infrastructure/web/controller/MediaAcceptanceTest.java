package com.sentinel.media.infrastructure.web.controller;

import com.sentinel.media.application.port.in.ApplyRetentionPolicyUseCase;
import com.sentinel.media.application.port.in.ApplyRetentionPolicyUseCase.RetentionResult;
import com.sentinel.media.application.port.out.MediaFileRepositoryPort;
import com.sentinel.media.domain.model.MediaFile;
import com.sentinel.media.domain.model.MediaStorageClass;
import com.sentinel.media.infrastructure.web.dto.ConfirmUploadRequest;
import com.sentinel.media.infrastructure.web.dto.MediaFileResponse;
import com.sentinel.media.infrastructure.web.dto.UploadUrlRequest;
import com.sentinel.media.infrastructure.web.dto.UploadUrlResponse;
import com.sentinel.media.infrastructure.web.dto.ViewUrlResponse;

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
import org.testcontainers.containers.localstack.LocalStackContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Cobre os critérios de aceite do piloto descritos em specs/05-media-service-spec.md. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@Testcontainers
class MediaAcceptanceTest {

    private static final String BUCKET = "sentinel-media-test";

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Container
    static LocalStackContainer localstack = new LocalStackContainer(DockerImageName.parse("localstack/localstack:4"))
            .withServices(LocalStackContainer.Service.S3);

    @TempDir
    static Path tempDir;

    private static KeyPair keyPair;
    private static S3Client testS3Client;
    private static final HttpClient HTTP_CLIENT = HttpClient.newHttpClient();

    @DynamicPropertySource
    static void overrideProperties(DynamicPropertyRegistry registry) throws NoSuchAlgorithmException, IOException {
        keyPair = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        Path publicKeyFile = tempDir.resolve("auth-public-test.pem");
        Files.writeString(publicKeyFile, toPem(keyPair.getPublic().getEncoded()));
        registry.add("sentinel.security.jwt.public-key-path", () -> publicKeyFile.toString());

        testS3Client = S3Client.builder()
                .endpointOverride(localstack.getEndpointOverride(LocalStackContainer.Service.S3))
                .region(Region.of(localstack.getRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(localstack.getAccessKey(), localstack.getSecretKey())))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
                .build();
        testS3Client.createBucket(CreateBucketRequest.builder().bucket(BUCKET).build());

        registry.add("sentinel.storage.s3.bucket", () -> BUCKET);
        registry.add("sentinel.storage.s3.region", localstack::getRegion);
        registry.add("sentinel.storage.s3.endpoint-override",
                () -> localstack.getEndpointOverride(LocalStackContainer.Service.S3).toString());
        registry.add("sentinel.storage.s3.access-key-id", localstack::getAccessKey);
        registry.add("sentinel.storage.s3.secret-access-key", localstack::getSecretKey);
        registry.add("sentinel.storage.s3.path-style-access-enabled", () -> true);
        registry.add("sentinel.storage.s3.upload-url-ttl", () -> "5m");
        registry.add("sentinel.storage.s3.view-url-ttl", () -> "15m");

        // RF04: transição elegível quase imediatamente; exclusão só quando expires_at
        // (calculado no confirm) já venceu — testes de retenção fixam expires_at no
        // passado diretamente via repositório, sem depender de espera em tempo real
        // (critério de aceite pede validar o mecanismo, não o prazo real).
        registry.add("sentinel.media.retention.transition-after", () -> "PT0S");
        registry.add("sentinel.media.retention.delete-after", () -> "PT1H");
        registry.add("sentinel.media.retention.check-interval", () -> "PT1H");
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ApplyRetentionPolicyUseCase applyRetentionPolicyUseCase;

    @Autowired
    private MediaFileRepositoryPort mediaFileRepositoryPort;

    @Test
    void fluxoCompletoDeUploadEVisualizacaoDeClipeDoPilotoViaApi() {
        UUID eventId = UUID.randomUUID();
        byte[] content = "conteudo-do-clipe".getBytes(StandardCharsets.UTF_8);

        UploadUrlResponse uploadUrl = requestUploadUrl(eventId);
        assertThat(uploadUrl.s3Key()).isEqualTo("media/" + eventId);
        assertThat(uploadUrl.expiresIn()).isEqualTo(300L);

        putViaPresignedUrl(uploadUrl.uploadUrl(), content);

        ResponseEntity<MediaFileResponse> confirmed = confirmUpload(
                new ConfirmUploadRequest(eventId, uploadUrl.s3Key(), content.length, "image/jpeg"));
        assertThat(confirmed.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(confirmed.getBody().storageClass()).isEqualTo(MediaStorageClass.STANDARD);

        ResponseEntity<ViewUrlResponse> viewUrlResponse = restTemplate.exchange(
                "/api/v1/media/" + eventId + "/view-url", HttpMethod.GET,
                authenticatedRequest(tokenWithRole("VISUALIZADOR")), ViewUrlResponse.class);
        assertThat(viewUrlResponse.getStatusCode()).isEqualTo(HttpStatus.OK);

        byte[] downloaded = getViaPresignedUrl(viewUrlResponse.getBody().viewUrl());
        assertThat(downloaded).isEqualTo(content);
    }

    @Test
    void exclusaoAntecipadaRemoveArquivoDoS3EDoRegistroRf05() {
        UUID eventId = UUID.randomUUID();
        byte[] content = "conteudo-sensivel".getBytes(StandardCharsets.UTF_8);
        UploadUrlResponse uploadUrl = requestUploadUrl(eventId);
        putViaPresignedUrl(uploadUrl.uploadUrl(), content);
        confirmUpload(new ConfirmUploadRequest(eventId, uploadUrl.s3Key(), content.length, "image/jpeg"));

        ResponseEntity<Void> deleteResponse = restTemplate.exchange(
                "/api/v1/media/" + eventId, HttpMethod.DELETE, authenticatedRequest(adminToken()), Void.class);
        assertThat(deleteResponse.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        ResponseEntity<String> viewAfterDelete = restTemplate.exchange(
                "/api/v1/media/" + eventId + "/view-url", HttpMethod.GET,
                authenticatedRequest(tokenWithRole("VISUALIZADOR")), String.class);
        assertThat(viewAfterDelete.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        assertThatThrownBy(() -> testS3Client.headObject(
                HeadObjectRequest.builder().bucket(BUCKET).key(uploadUrl.s3Key()).build()))
                .isInstanceOf(NoSuchKeyException.class);
    }

    @Test
    void politicaDeRetencaoMoveParaArmazenamentoArquivalEDepoisExcluiRf04() {
        UUID eventIdParaTransicao = UUID.randomUUID();
        UploadUrlResponse uploadUrl = requestUploadUrl(eventIdParaTransicao);
        putViaPresignedUrl(uploadUrl.uploadUrl(), "conteudo-a".getBytes(StandardCharsets.UTF_8));
        confirmUpload(new ConfirmUploadRequest(eventIdParaTransicao, uploadUrl.s3Key(), 10, "image/jpeg"));

        RetentionResult transitionResult = applyRetentionPolicyUseCase.applyRetentionPolicy();
        assertThat(transitionResult.transitionedToArchival()).isGreaterThanOrEqualTo(1);

        String storageClassAfterTransition = testS3Client.headObject(
                HeadObjectRequest.builder().bucket(BUCKET).key(uploadUrl.s3Key()).build())
                .storageClassAsString();
        assertThat(storageClassAfterTransition).isEqualTo("GLACIER_IR");

        ResponseEntity<ViewUrlResponse> stillViewable = restTemplate.exchange(
                "/api/v1/media/" + eventIdParaTransicao + "/view-url", HttpMethod.GET,
                authenticatedRequest(tokenWithRole("VISUALIZADOR")), ViewUrlResponse.class);
        assertThat(stillViewable.getStatusCode()).isEqualTo(HttpStatus.OK);

        UUID eventIdExpirado = UUID.randomUUID();
        String s3KeyExpirado = MediaFile.s3KeyForEvent(eventIdExpirado);
        testS3Client.putObject(
                PutObjectRequest.builder().bucket(BUCKET).key(s3KeyExpirado).build(),
                RequestBody.fromString("conteudo-b"));
        mediaFileRepositoryPort.save(new MediaFile(
                UUID.randomUUID(), eventIdExpirado, s3KeyExpirado, "image/jpeg", 10L,
                MediaStorageClass.STANDARD,
                Instant.now().minus(200, ChronoUnit.DAYS),
                Instant.now().minusSeconds(1)));

        RetentionResult deletionResult = applyRetentionPolicyUseCase.applyRetentionPolicy();
        assertThat(deletionResult.deleted()).isGreaterThanOrEqualTo(1);

        assertThatThrownBy(() -> testS3Client.headObject(
                HeadObjectRequest.builder().bucket(BUCKET).key(s3KeyExpirado).build()))
                .isInstanceOf(NoSuchKeyException.class);
        ResponseEntity<String> viewAfterExpiration = restTemplate.exchange(
                "/api/v1/media/" + eventIdExpirado + "/view-url", HttpMethod.GET,
                authenticatedRequest(tokenWithRole("VISUALIZADOR")), String.class);
        assertThat(viewAfterExpiration.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void escritaSemTokenEhRejeitada() {
        ResponseEntity<String> response = restTemplate.postForEntity(
                "/api/v1/media/upload-url", new UploadUrlRequest(UUID.randomUUID()), String.class);

        assertThat(response.getStatusCode()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    @Test
    void exclusaoComRoleOperadorEhRejeitadaRf05EhRestritaAAdmin() {
        UUID eventId = UUID.randomUUID();
        ResponseEntity<String> response = restTemplate.exchange(
                "/api/v1/media/" + eventId, HttpMethod.DELETE,
                authenticatedRequest(tokenWithRole("OPERADOR")), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    private UploadUrlResponse requestUploadUrl(UUID eventId) {
        HttpEntity<UploadUrlRequest> request = new HttpEntity<>(new UploadUrlRequest(eventId), authHeaders(adminToken()));
        ResponseEntity<UploadUrlResponse> response = restTemplate.postForEntity(
                "/api/v1/media/upload-url", request, UploadUrlResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody();
    }

    private ResponseEntity<MediaFileResponse> confirmUpload(ConfirmUploadRequest request) {
        HttpEntity<ConfirmUploadRequest> entity = new HttpEntity<>(request, authHeaders(adminToken()));
        return restTemplate.postForEntity("/api/v1/media/confirm", entity, MediaFileResponse.class);
    }

    private static void putViaPresignedUrl(String presignedUrl, byte[] content) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(presignedUrl))
                    .PUT(HttpRequest.BodyPublishers.ofByteArray(content))
                    .build();
            HttpResponse<Void> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.discarding());
            assertThat(response.statusCode()).isEqualTo(200);
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    private static byte[] getViaPresignedUrl(String presignedUrl) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(presignedUrl)).GET().build();
            HttpResponse<byte[]> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofByteArray());
            assertThat(response.statusCode()).isEqualTo(200);
            return response.body();
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    private <T> HttpEntity<T> authenticatedRequest(String token) {
        return new HttpEntity<>(authHeaders(token));
    }

    private static HttpHeaders authHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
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
        String base64 = java.util.Base64.getEncoder().encodeToString(derBytes);
        StringBuilder pem = new StringBuilder();
        pem.append("-----BEGIN PUBLIC KEY-----\n");
        for (int i = 0; i < base64.length(); i += 64) {
            pem.append(base64, i, Math.min(i + 64, base64.length())).append('\n');
        }
        pem.append("-----END PUBLIC KEY-----\n");
        return pem.toString();
    }
}
