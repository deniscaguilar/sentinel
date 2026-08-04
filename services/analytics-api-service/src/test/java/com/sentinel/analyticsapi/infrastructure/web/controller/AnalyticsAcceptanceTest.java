package com.sentinel.analyticsapi.infrastructure.web.controller;

import com.sentinel.analyticsapi.application.port.out.HistoricalEventQueryPort;
import com.sentinel.analyticsapi.domain.model.HistoricalQueryHandle;
import com.sentinel.analyticsapi.domain.model.HistoricalQueryRequest;
import com.sentinel.analyticsapi.domain.model.HistoricalQueryResult;
import com.sentinel.analyticsapi.domain.model.QueryState;
import com.sentinel.analyticsapi.infrastructure.web.dto.HistoricalQueryResultResponse;
import com.sentinel.analyticsapi.infrastructure.web.dto.HistoricalQueryStartResponse;
import com.sentinel.analyticsapi.infrastructure.web.dto.PeopleFlowPointResponse;
import com.sentinel.analyticsapi.infrastructure.web.dto.RecentIncidentResponse;
import com.sentinel.analyticsapi.infrastructure.web.dto.SummaryResponse;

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
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Cobre os critérios de aceite do piloto descritos em
 * specs/08-analytics-api-service-spec.md. correlation-enrichment-service,
 * alerting-service e media-service são simulados via {@code HttpServer} do
 * JDK (mesmo padrão já usado no device-fleet-service para o stub do
 * camera-management-service) — este serviço não tem banco/fila próprios
 * (é somente leitura/agregação via API, ver Log de decisões), então não há
 * necessidade de Testcontainers aqui.
 *
 * Athena é Ultimate-only no LocalStack (confirmado nesta sessão, mesma
 * limitação já registrada para IoT no device-fleet-service) — RF05 é coberto
 * com um {@link HistoricalEventQueryPort} fake via {@link FakeAthenaConfig},
 * validando o contrato assíncrono (start + poll) do endpoint, não a
 * integração real com Athena/S3.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
class AnalyticsAcceptanceTest {

    private static final UUID SITE_ID = UUID.randomUUID();
    private static final UUID CAMERA_ID = UUID.randomUUID();
    private static final UUID INCIDENT_ABANDONED_ID = UUID.randomUUID();
    private static final UUID INCIDENT_PERSON_COUNT_ID = UUID.randomUUID();
    private static final UUID INCIDENT_LOITERING_ID = UUID.randomUUID();
    private static final UUID EVENT_A = UUID.randomUUID();
    private static final UUID EVENT_B = UUID.randomUUID();
    private static final UUID EVENT_C = UUID.randomUUID();
    private static final Instant T1 = Instant.parse("2026-08-01T10:00:00Z");
    private static final Instant T2 = Instant.parse("2026-08-01T11:00:00Z");
    private static final Instant T3 = Instant.parse("2026-08-01T12:00:00Z");

    @TempDir
    static Path tempDir;

    private static KeyPair keyPair;
    private static HttpServer correlationEnrichmentStub;
    private static HttpServer alertingStub;
    private static HttpServer mediaStub;

    @DynamicPropertySource
    static void overrideProperties(DynamicPropertyRegistry registry) throws Exception {
        keyPair = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        Path publicKeyFile = tempDir.resolve("auth-public-test.pem");
        Files.writeString(publicKeyFile, toPem(keyPair.getPublic().getEncoded()));
        registry.add("sentinel.security.jwt.public-key-path", () -> publicKeyFile.toString());

        correlationEnrichmentStub = startCorrelationEnrichmentStub();
        registry.add("sentinel.integration.correlation-enrichment.base-url",
                () -> "http://localhost:" + correlationEnrichmentStub.getAddress().getPort());

        alertingStub = startAlertingStub();
        registry.add("sentinel.integration.alerting.base-url",
                () -> "http://localhost:" + alertingStub.getAddress().getPort());

        mediaStub = startMediaStub();
        registry.add("sentinel.integration.media.base-url",
                () -> "http://localhost:" + mediaStub.getAddress().getPort());

        registry.add("sentinel.analytics.incidents-page-size", () -> 200);
        registry.add("sentinel.analytics.max-pages-per-query", () -> 50);
    }

    @AfterAll
    static void tearDown() {
        correlationEnrichmentStub.stop(0);
        alertingStub.stop(0);
        mediaStub.stop(0);
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void summaryAgregaIncidentesEAlertasDoSiteRf01() {
        ResponseEntity<SummaryResponse> response = restTemplate.exchange(
                "/api/v1/analytics/summary?site_id=" + SITE_ID + "&from=" + T1.minusSeconds(60) + "&to=" + T3.plusSeconds(60),
                HttpMethod.GET, authenticatedRequest(tokenWithRole("VISUALIZADOR")), SummaryResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        SummaryResponse body = response.getBody();
        assertThat(body.totalIncidents()).isEqualTo(3);
        assertThat(body.incidentsByType())
                .containsEntry("object.abandoned", 1L)
                .containsEntry("person.count", 1L)
                .containsEntry("person.loitering", 1L);
        assertThat(body.incidentsByStatus()).containsEntry("OPEN", 2L).containsEntry("CLOSED", 1L);
        assertThat(body.totalAlerts()).isEqualTo(2);
        assertThat(body.alertsByStatus()).containsEntry("SENT", 1L).containsEntry("FAILED", 1L);
    }

    @Test
    void peopleFlowDerivaDosIncidentesPersonCountRf02() {
        ResponseEntity<PeopleFlowPointResponse[]> response = restTemplate.exchange(
                "/api/v1/analytics/people-flow?site_id=" + SITE_ID + "&from=" + T1.minusSeconds(60) + "&to=" + T3.plusSeconds(60),
                HttpMethod.GET, authenticatedRequest(tokenWithRole("VISUALIZADOR")), PeopleFlowPointResponse[].class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
        assertThat(response.getBody()[0].count()).isEqualTo(5);
        assertThat(response.getBody()[0].cameraId()).isEqualTo(CAMERA_ID);
    }

    @Test
    void incidentesRecentesResolvemLinkDeMidiaOuNuloRf03() {
        ResponseEntity<RecentIncidentResponse[]> response = restTemplate.exchange(
                "/api/v1/analytics/incidents/recent?site_id=" + SITE_ID + "&limit=10",
                HttpMethod.GET, authenticatedRequest(tokenWithRole("VISUALIZADOR")), RecentIncidentResponse[].class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<UUID, RecentIncidentResponse> byId = new ConcurrentHashMap<>();
        for (RecentIncidentResponse item : response.getBody()) {
            byId.put(item.id(), item);
        }
        assertThat(byId.get(INCIDENT_ABANDONED_ID).mediaViewUrl()).isEqualTo("https://media.example/eventB");
        assertThat(byId.get(INCIDENT_PERSON_COUNT_ID).mediaViewUrl()).isNull();
        assertThat(byId.get(INCIDENT_LOITERING_ID).mediaViewUrl()).isNull();
    }

    @Test
    void exportGeraCsvComUmaLinhaPorIncidenteRf04() {
        ResponseEntity<String> response = restTemplate.exchange(
                "/api/v1/analytics/export?site_id=" + SITE_ID + "&from=" + T1.minusSeconds(60) + "&to=" + T3.plusSeconds(60) + "&format=csv",
                HttpMethod.GET, authenticatedRequest(tokenWithRole("VISUALIZADOR")), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getContentType().toString()).startsWith("text/csv");
        String[] lines = response.getBody().split("\n");
        assertThat(lines[0]).isEqualTo("id,incident_type,site_id,camera_id,first_event_at,last_event_at,event_count,status,alerted_at");
        assertThat(lines).hasSize(4);
    }

    @Test
    void exportComFormatoNaoSuportadoRetorna400() {
        ResponseEntity<String> response = restTemplate.exchange(
                "/api/v1/analytics/export?site_id=" + SITE_ID + "&from=" + T1 + "&to=" + T3 + "&format=pdf",
                HttpMethod.GET, authenticatedRequest(tokenWithRole("VISUALIZADOR")), String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void consultaHistoricaAssincronaIniciaEPermiteConsultarResultadoRf05() {
        ResponseEntity<HistoricalQueryStartResponse> started = restTemplate.exchange(
                "/api/v1/analytics/historical/query?site_id=" + SITE_ID + "&from=" + T1 + "&to=" + T3,
                HttpMethod.POST, authenticatedRequest(tokenWithRole("VISUALIZADOR")), HistoricalQueryStartResponse.class);

        assertThat(started.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(started.getBody().status()).isEqualTo("QUEUED");
        String queryExecutionId = started.getBody().queryExecutionId();

        ResponseEntity<HistoricalQueryResultResponse> result = restTemplate.exchange(
                "/api/v1/analytics/historical/query/" + queryExecutionId,
                HttpMethod.GET, authenticatedRequest(tokenWithRole("VISUALIZADOR")), HistoricalQueryResultResponse.class);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getBody().status()).isEqualTo("SUCCEEDED");
        assertThat(result.getBody().columns()).containsExactly("event_type", "day", "event_count");
    }

    @Test
    void requisicaoSemTokenEhRejeitadaRnf02() {
        ResponseEntity<String> response = restTemplate.getForEntity(
                "/api/v1/analytics/summary?site_id=" + SITE_ID + "&from=" + T1 + "&to=" + T3, String.class);

        assertThat(response.getStatusCode()).isIn(HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN);
    }

    private <T> HttpEntity<T> authenticatedRequest(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return new HttpEntity<>(headers);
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

    private static HttpServer startCorrelationEnrichmentStub() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/incidents", exchange -> {
            String path = exchange.getRequestURI().getPath();
            byte[] bytes;
            if (path.equals("/api/v1/incidents")) {
                bytes = incidentsPage().getBytes(StandardCharsets.UTF_8);
            } else {
                String id = path.substring("/api/v1/incidents/".length());
                bytes = incidentDetail(UUID.fromString(id)).getBytes(StandardCharsets.UTF_8);
            }
            respondJson(exchange, 200, bytes);
        });
        server.start();
        return server;
    }

    private static HttpServer startAlertingStub() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/alerts", exchange -> respondJson(exchange, 200, alertsPage().getBytes(StandardCharsets.UTF_8)));
        server.start();
        return server;
    }

    private static HttpServer startMediaStub() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/media/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String eventId = path.substring("/api/v1/media/".length(), path.length() - "/view-url".length());
            if (eventId.equals(EVENT_B.toString())) {
                String body = "{\"viewUrl\":\"https://media.example/eventB\",\"expiresIn\":900}";
                respondJson(exchange, 200, body.getBytes(StandardCharsets.UTF_8));
            } else {
                respondJson(exchange, 404, "{\"detail\":\"não encontrado\"}".getBytes(StandardCharsets.UTF_8));
            }
        });
        server.start();
        return server;
    }

    private static void respondJson(com.sun.net.httpserver.HttpExchange exchange, int status, byte[] body) throws IOException {
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(body);
        }
    }

    private static String incidentsPage() {
        String content = String.join(",",
                incidentJson(INCIDENT_PERSON_COUNT_ID, "person.count", T2, T2, 1, "OPEN", "{\"count\":5}", null),
                incidentJson(INCIDENT_ABANDONED_ID, "object.abandoned", T1, T1, 2, "OPEN", "{}", null),
                incidentJson(INCIDENT_LOITERING_ID, "person.loitering", T3, T3, 4, "CLOSED", "{}", T3.toString()));
        return "{\"content\":[" + content + "],\"page\":0,\"size\":200,\"totalElements\":3,\"totalPages\":1}";
    }

    private static String incidentJson(
            UUID id, String type, Instant first, Instant last, int count, String status, String metadataJson, String alertedAt) {
        return "{\"id\":\"" + id + "\",\"incidentType\":\"" + type + "\",\"siteId\":\"" + SITE_ID + "\","
                + "\"cameraId\":\"" + CAMERA_ID + "\",\"firstEventAt\":\"" + first + "\",\"lastEventAt\":\"" + last + "\","
                + "\"eventCount\":" + count + ",\"status\":\"" + status + "\",\"metadata\":" + metadataJson + ","
                + "\"alertedAt\":" + (alertedAt == null ? "null" : "\"" + alertedAt + "\"") + "}";
    }

    private static String incidentDetail(UUID incidentId) {
        List<UUID> eventIds;
        String incidentJson;
        if (incidentId.equals(INCIDENT_ABANDONED_ID)) {
            eventIds = List.of(EVENT_A, EVENT_B);
            incidentJson = incidentJson(INCIDENT_ABANDONED_ID, "object.abandoned", T1, T1, 2, "OPEN", "{}", null);
        } else if (incidentId.equals(INCIDENT_PERSON_COUNT_ID)) {
            eventIds = List.of();
            incidentJson = incidentJson(INCIDENT_PERSON_COUNT_ID, "person.count", T2, T2, 1, "OPEN", "{\"count\":5}", null);
        } else {
            eventIds = List.of(EVENT_C);
            incidentJson = incidentJson(INCIDENT_LOITERING_ID, "person.loitering", T3, T3, 4, "CLOSED", "{}", T3.toString());
        }
        String eventIdsJson = eventIds.stream().map(id -> "\"" + id + "\"").reduce((a, b) -> a + "," + b).orElse("");
        return "{\"incident\":" + incidentJson + ",\"eventIds\":[" + eventIdsJson + "]}";
    }

    private static String alertsPage() {
        String content = String.join(",",
                alertJson("SENT"),
                alertJson("FAILED"));
        return "{\"content\":[" + content + "],\"page\":0,\"size\":200,\"totalElements\":2,\"totalPages\":1}";
    }

    private static String alertJson(String status) {
        return "{\"id\":\"" + UUID.randomUUID() + "\",\"incidentId\":\"" + INCIDENT_ABANDONED_ID + "\","
                + "\"siteId\":\"" + SITE_ID + "\",\"channel\":\"email\",\"recipient\":\"ops@example.com\","
                + "\"status\":\"" + status + "\",\"sentAt\":\"" + T1 + "\",\"acknowledgedAt\":null,\"acknowledgedBy\":null}";
    }

    @TestConfiguration
    static class FakeAthenaConfig {

        @Bean
        @Primary
        HistoricalEventQueryPort fakeHistoricalEventQueryPort() {
            return new HistoricalEventQueryPort() {

                @Override
                public HistoricalQueryHandle startQuery(HistoricalQueryRequest request) {
                    return new HistoricalQueryHandle(UUID.randomUUID().toString(), QueryState.QUEUED);
                }

                @Override
                public HistoricalQueryResult fetchResult(String queryExecutionId) {
                    return new HistoricalQueryResult(
                            queryExecutionId,
                            QueryState.SUCCEEDED,
                            List.of("event_type", "day", "event_count"),
                            List.of(Map.of("event_type", "object.abandoned", "day", "2026-08-01", "event_count", "2")),
                            null);
                }
            };
        }
    }
}
