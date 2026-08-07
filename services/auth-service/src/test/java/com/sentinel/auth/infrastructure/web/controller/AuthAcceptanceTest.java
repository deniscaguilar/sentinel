package com.sentinel.auth.infrastructure.web.controller;

import com.sentinel.auth.application.port.in.CreateUserUseCase;
import com.sentinel.auth.domain.model.Role;
import com.sentinel.auth.infrastructure.web.dto.AuthTokensResponse;
import com.sentinel.auth.infrastructure.web.dto.CreateUserRequest;
import com.sentinel.auth.infrastructure.web.dto.LoginRequest;
import com.sentinel.auth.infrastructure.web.dto.LogoutRequest;
import com.sentinel.auth.infrastructure.web.dto.RefreshRequest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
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

import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Cobre os critérios de aceite do piloto descritos em specs/09-auth-service-spec.md. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@Testcontainers
class AuthAcceptanceTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @TempDir
    static Path tempKeysDir;

    private static int userCounter = 0;
    private static final UUID TENANT_ID = UUID.randomUUID();

    @DynamicPropertySource
    static void overrideProperties(DynamicPropertyRegistry registry) {
        registry.add("sentinel.auth.jwt.private-key-path", () -> tempKeysDir.resolve("private.pem").toString());
        registry.add("sentinel.auth.jwt.public-key-path", () -> tempKeysDir.resolve("public.pem").toString());
        // Todas as chamadas de login deste teste partem do mesmo IP (localhost);
        // o rate limiting em si já é coberto por LoginRateLimiterTest.
        registry.add("sentinel.auth.login-rate-limit.max-attempts", () -> 1000);
    }

    @Autowired
    private TestRestTemplate restTemplate;
    @Autowired
    private CreateUserUseCase createUserUseCase;

    @Test
    void loginFuncionalParaUsuarioDoPiloto() {
        String email = uniqueEmail("admin");
        createUserUseCase.createUser(email, "SenhaForte123", Role.ADMIN, TENANT_ID);

        ResponseEntity<AuthTokensResponse> response = restTemplate.postForEntity(
                "/api/v1/auth/login", new LoginRequest(email, "SenhaForte123"), AuthTokensResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().accessToken()).isNotBlank();
        assertThat(response.getBody().refreshToken()).isNotBlank();
    }

    @Test
    void rejeitaCredenciaisInvalidas() {
        ResponseEntity<String> response = restTemplate.postForEntity(
                "/api/v1/auth/login", new LoginRequest("inexistente@sentinel.local", "qualquer"), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void visualizadorNaoConsegueCriarUsuario() {
        String email = uniqueEmail("viewer");
        createUserUseCase.createUser(email, "SenhaForte123", Role.VISUALIZADOR, TENANT_ID);
        AuthTokensResponse tokens = login(email, "SenhaForte123");

        HttpEntity<CreateUserRequest> request = authenticatedRequest(
                new CreateUserRequest(uniqueEmail("outro"), "SenhaForte123", Role.OPERADOR), tokens.accessToken());

        ResponseEntity<String> response = restTemplate.postForEntity("/api/v1/users", request, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void adminConsegueCriarUsuario() {
        String email = uniqueEmail("admin2");
        createUserUseCase.createUser(email, "SenhaForte123", Role.ADMIN, TENANT_ID);
        AuthTokensResponse tokens = login(email, "SenhaForte123");

        HttpEntity<CreateUserRequest> request = authenticatedRequest(
                new CreateUserRequest(uniqueEmail("novo"), "SenhaForte123", Role.OPERADOR), tokens.accessToken());

        ResponseEntity<String> response = restTemplate.postForEntity("/api/v1/users", request, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void endpointProtegidoRejeitaRequisicaoSemToken() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/v1/users", String.class);

        assertThat(response.getStatusCode()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    @Test
    void endpointProtegidoRejeitaTokenInvalido() {
        HttpEntity<Void> request = authenticatedRequest(null, "token-invalido-e-malformado");

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/v1/users", HttpMethod.GET, request, String.class);

        assertThat(response.getStatusCode()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    @Test
    void refreshRotacionaTokenERevogaOAntigo() {
        String email = uniqueEmail("refresh");
        createUserUseCase.createUser(email, "SenhaForte123", Role.OPERADOR, TENANT_ID);
        AuthTokensResponse original = login(email, "SenhaForte123");

        ResponseEntity<AuthTokensResponse> refreshed = restTemplate.postForEntity(
                "/api/v1/auth/refresh", new RefreshRequest(original.refreshToken()), AuthTokensResponse.class);

        assertThat(refreshed.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(refreshed.getBody()).isNotNull();
        assertThat(refreshed.getBody().refreshToken()).isNotEqualTo(original.refreshToken());

        ResponseEntity<String> reuseOldToken = restTemplate.postForEntity(
                "/api/v1/auth/refresh", new RefreshRequest(original.refreshToken()), String.class);
        assertThat(reuseOldToken.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void logoutRevogaRefreshToken() {
        String email = uniqueEmail("logout");
        createUserUseCase.createUser(email, "SenhaForte123", Role.OPERADOR, TENANT_ID);
        AuthTokensResponse tokens = login(email, "SenhaForte123");

        ResponseEntity<Void> logoutResponse = restTemplate.postForEntity(
                "/api/v1/auth/logout", new LogoutRequest(tokens.refreshToken()), Void.class);
        assertThat(logoutResponse.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        ResponseEntity<String> reuseAfterLogout = restTemplate.postForEntity(
                "/api/v1/auth/refresh", new RefreshRequest(tokens.refreshToken()), String.class);
        assertThat(reuseAfterLogout.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void publicKeyEndpointExpoeChaveParaValidacaoLocal() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/v1/auth/public-key", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("BEGIN PUBLIC KEY");
    }

    private AuthTokensResponse login(String email, String password) {
        ResponseEntity<AuthTokensResponse> response = restTemplate.postForEntity(
                "/api/v1/auth/login", new LoginRequest(email, password), AuthTokensResponse.class);
        return response.getBody();
    }

    private <T> HttpEntity<T> authenticatedRequest(T body, String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        return new HttpEntity<>(body, headers);
    }

    private static synchronized String uniqueEmail(String prefix) {
        userCounter++;
        return prefix + userCounter + "@sentinel.local";
    }
}
