package com.novapay.integration;

import com.jayway.jsonpath.JsonPath;
import com.novapay.entity.Payment;
import com.novapay.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.test.web.server.LocalManagementPort;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import jakarta.servlet.http.Cookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full-stack test against a real PostgreSQL (Testcontainers): Flyway migrations, JPA mapping,
 * REST API, error handling and actuator health. Runs in "mvn verify" (Failsafe, *IT suffix).
 * Skipped automatically when Docker is not available.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
        // Satisfy the ${DB_USERNAME}/${DB_PASSWORD} placeholders; the real connection details
        // come from the Testcontainers @ServiceConnection below and take precedence.
        "DB_USERNAME=unused-in-tests",
        "DB_PASSWORD=unused-in-tests",
        "management.server.port=0"
})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class PaymentApiIT {

    private static final String BASE = "/api/v1/payments";
    @LocalServerPort
    private int port;

    @LocalManagementPort
    private int managementPort;

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
        new PostgreSQLContainer("postgres:16-alpine");

        // Lifecycle is managed automatically by the Testcontainers JUnit extension.
    @SuppressWarnings("resource")
    @Container
    static GenericContainer<?> redis = new GenericContainer<>(
            DockerImageName.parse("redis:7-alpine"))
            .withExposedPorts(6379)
            .waitingFor(Wait.forListeningPort());

    @DynamicPropertySource
    static void redisProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", redis::getFirstMappedPort);
    }

    private HttpResponse<String> managementGet(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + managementPort + path))
                .GET()
                .build();

        return HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // Test-only decoder: no live Keycloak dependency in integration tests.
    @MockitoBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void cleanDatabase() {
        paymentRepository.deleteAll();

        when(jwtDecoder.decode(anyString())).thenReturn(
                Jwt.withTokenValue("integration-test-token")
                        .header("alg", "none")
                        .claim("sub", "integration-test")
                        .build()
        );
    }

    private String createPayment(String sender, String receiver, String amount, String currency) throws Exception {
        String body = """
                {"senderAccount":"%s","receiverAccount":"%s","amount":%s,"currency":"%s"}
                """.formatted(sender, receiver, amount, currency);
        MvcResult result = mockMvc.perform(
        post(BASE)
                .with(authenticatedJwt())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.paymentId");
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor authenticatedJwt() {
        return jwt().jwt(token -> token
                .subject("integration-test-user")
                .claim("preferred_username", "integration-test"));
    }

    // ---------- operations ----------

    @Test
    @WithAnonymousUser
    void paymentEndpoints_rejectRequestsWithoutAuthentication() throws Exception {
        mockMvc.perform(get(BASE))
                .andExpect(status().isUnauthorized());
    }


    @Test
    void health_reportsUpIncludingDatabase() throws Exception {
        HttpResponse<String> response = managementGet("/actuator/health");

        assertThat(response.statusCode()).isEqualTo(200);

        String statusValue = JsonPath.read(response.body(), "$.status");
        String dbStatus = JsonPath.read(response.body(), "$.components.db.status");
        String redisStatus = JsonPath.read(response.body(), "$.components.redis.status");

        assertThat(statusValue).isEqualTo("UP");
        assertThat(dbStatus).isEqualTo("UP");
        assertThat(redisStatus).isEqualTo("UP");

        assertThat(response.headers().firstValue("X-Content-Type-Options").orElse(""))
                .isEqualTo("nosniff");
    }

    @Test
    void redisBackedSession_createRetrieveAndInvalidate() throws Exception {
        // Create a session and capture the session cookie issued by Spring Session.
        MvcResult createResult = mockMvc.perform(post("/api/v1/demo-session").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").isNotEmpty())
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andReturn();

        Cookie sessionCookie = createResult.getResponse().getCookie("SESSION");
        assertThat(sessionCookie).isNotNull();

        String sessionId = JsonPath.read(
                createResult.getResponse().getContentAsString(), "$.sessionId");

        // Reuse the cookie: the session must be retrieved from Redis.
        mockMvc.perform(get("/api/v1/demo-session").cookie(sessionCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value(sessionId))
                .andExpect(jsonPath("$.message").value("Demo session retrieved"));

        // Invalidate the Redis-backed session.
        mockMvc.perform(delete("/api/v1/demo-session").cookie(sessionCookie).with(csrf()))
                .andExpect(status().isNoContent());

        // The invalidated session must no longer be available.
        mockMvc.perform(get("/api/v1/demo-session").cookie(sessionCookie))
                .andExpect(status().isNotFound());
    }

    @Test
    void malformedQueryParameters_returnBadRequestWithSecurityHeaders() throws Exception {
        HttpClient client = HttpClient.newHttpClient();

        String[] paths = {
                "/api/v1/payments?=&page=0&size=20",
                "/api/v1/payments?status=PENDING&=&size=20",
                "/api/v1/payments?status=PENDING&page=0&="
        };

        for (String path : paths) {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("http://localhost:" + port + path))
                    .header("Authorization", "Bearer integration-test-token")
                    .GET()
                    .build();

            HttpResponse<String> response =
                    client.send(request, HttpResponse.BodyHandlers.ofString());

            assertThat(response.statusCode()).isEqualTo(400);
            assertThat(response.body())
                    .contains("Malformed query parameters");

            assertThat(response.headers()
                    .firstValue("X-Content-Type-Options").orElse(""))
                    .isEqualTo("nosniff");

            assertThat(response.headers()
                    .firstValue("Cross-Origin-Resource-Policy").orElse(""))
                    .isEqualTo("same-origin");
        }
    }

    @Test
    void livenessAndReadinessProbes_reportUp() throws Exception {
        HttpResponse<String> liveness =
                managementGet("/actuator/health/liveness");

        assertThat(liveness.statusCode()).isEqualTo(200);

        String livenessStatus = JsonPath.read(liveness.body(), "$.status");
        assertThat(livenessStatus).isEqualTo("UP");

        HttpResponse<String> readiness =
                managementGet("/actuator/health/readiness");

        assertThat(readiness.statusCode()).isEqualTo(200);

        String readinessStatus = JsonPath.read(readiness.body(), "$.status");
        assertThat(readinessStatus).isEqualTo("UP");
    }

    @Test
    void info_exposesApplicationMetadata() throws Exception {
        HttpResponse<String> response = managementGet("/actuator/info");

        assertThat(response.statusCode()).isEqualTo(200);

        String appName = JsonPath.read(response.body(), "$.app.name");
        String releaseTrack = JsonPath.read(response.body(), "$.app.release-track");

        assertThat(appName).isEqualTo("NovaPay Payments API");
        assertThat(releaseTrack).isEqualTo("canary-v2");
    }

    @Test
    void flywayMigrations_areAppliedSuccessfully() {
        Integer applied = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM flyway_schema_history WHERE success = true", Integer.class);
        assertThat(applied).isGreaterThanOrEqualTo(3);
    }

    @Test
    void openApiDocumentation_publishesPaymentOperations() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/v1/payments")))
                .andExpect(jsonPath("$['paths']['/api/v1/payments']['post']").exists())
                .andExpect(jsonPath("$['paths']['/api/v1/payments']['get']").exists())
                .andExpect(jsonPath("$['paths']['/api/v1/payments/{paymentId}']['get']").exists())
                .andExpect(jsonPath("$['paths']['/api/v1/payments/{paymentId}/status']['get']").exists())
                .andExpect(jsonPath("$['paths']['/api/v1/payments/{paymentId}/status']['patch']").exists())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat").value("JWT"))
                .andExpect(jsonPath("$.paths['/api/v1/payments'].post.security[0].bearerAuth").exists());
    }

    @Test
    void oldAndNewApplicationVersions_canWriteFailureReasonColumns() {
        UUID legacyId = UUID.randomUUID();

        // Simulate an older application inserting into failure_reason.
        jdbcTemplate.update("""
                INSERT INTO payments (
                    id, sender_account, receiver_account, amount,
                    currency, status, created_at, updated_at,
                    version, failure_reason
                )
                VALUES (
                    ?, 'ACC100001', 'ACC200002', 10.00,
                    'USD', 'FAILED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,
                    0, ?
                )
                """, legacyId, "Legacy application failure");

        assertFailureColumnsMatch(legacyId, "Legacy application failure");

        // Simulate an older application updating failure_reason.
        jdbcTemplate.update(
                "UPDATE payments SET failure_reason = ? WHERE id = ?",
                "Updated by legacy application", legacyId);

        assertFailureColumnsMatch(legacyId, "Updated by legacy application");

        // Simulate a newer application inserting directly into failure_details.
        UUID modernId = UUID.randomUUID();

        jdbcTemplate.update("""
                INSERT INTO payments (
                    id, sender_account, receiver_account, amount,
                    currency, status, created_at, updated_at,
                    version, failure_details
                )
                VALUES (
                    ?, 'ACC100001', 'ACC200002', 10.00,
                    'USD', 'FAILED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,
                    0, ?
                )
                """, modernId, "Modern application failure");

        assertFailureColumnsMatch(modernId, "Modern application failure");

        // Simulate a newer application updating failure_details.
        jdbcTemplate.update(
                "UPDATE payments SET failure_details = ? WHERE id = ?",
                "Updated by modern application", modernId);

        assertFailureColumnsMatch(modernId, "Updated by modern application");
    }

    @Test
    void compatibilityTrigger_handlesNullAndRejectsConflictingDualWrites() {
        UUID id = UUID.randomUUID();

        jdbcTemplate.update("""
                INSERT INTO payments (
                    id, sender_account, receiver_account, amount,
                    currency, status, created_at, updated_at,
                    version, failure_reason
                )
                VALUES (
                    ?, 'ACC100001', 'ACC200002', 10.00,
                    'USD', 'FAILED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,
                    0, ?
                )
                """, id, "Initial legacy failure");

        // Clearing the legacy column must clear its replacement as well.
        jdbcTemplate.update(
                "UPDATE payments SET failure_reason = NULL WHERE id = ?", id);
        assertFailureColumnsMatch(id, null);

        // A caller must not be able to write contradictory values to both columns.
        assertThatThrownBy(() -> jdbcTemplate.update("""
                UPDATE payments
                SET failure_reason = ?, failure_details = ?
                WHERE id = ?
                """, "Legacy value", "Different new value", id))
                .isInstanceOf(org.springframework.dao.DataAccessException.class);

        // The rejected statement must leave the previously consistent row unchanged.
        assertFailureColumnsMatch(id, null);
    }

    private void assertFailureColumnsMatch(UUID id, String expected) {
        var columns = jdbcTemplate.queryForMap(
                "SELECT failure_reason, failure_details FROM payments WHERE id = ?",
                id);

        assertThat(columns.get("failure_reason")).isEqualTo(expected);
        assertThat(columns.get("failure_details")).isEqualTo(expected);
    }

    // ---------- payment lifecycle ----------

    @Test
    void paymentLifecycle_createReadStatusUpdateAndConflict() throws Exception {
        String id = createPayment("ACC100001", "ACC200002", "250.75", "USD");

        // persisted correctly
        Payment stored = paymentRepository.findById(UUID.fromString(id)).orElseThrow();
        assertThat(stored.getAmount()).isEqualByComparingTo("250.75");
        assertThat(stored.getCreatedAt()).isNotNull();

        mockMvc.perform(get(BASE + "/" + id).with(authenticatedJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentId").value(id))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.amount").value(250.75))
                .andExpect(jsonPath("$.currency").value("USD"));

        mockMvc.perform(get(BASE + "/" + id + "/status").with(authenticatedJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));

        mockMvc.perform(patch(BASE + "/" + id + "/status").with(authenticatedJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(get(BASE + "/" + id + "/status").with(authenticatedJwt()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // terminal state cannot change again
        mockMvc.perform(patch(BASE + "/" + id + "/status").with(authenticatedJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"FAILED\",\"failureReason\":\"too late\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void failedPayment_storesFailureReason() throws Exception {
        String id = createPayment("ACC100001", "ACC200002", "10", "EUR");

        mockMvc.perform(patch(BASE + "/" + id + "/status").with(authenticatedJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"FAILED\",\"failureReason\":\"Insufficient funds (simulated)\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.failureReason").value("Insufficient funds (simulated)"));

        mockMvc.perform(get(BASE + "/" + id).with(authenticatedJwt()))
                .andExpect(jsonPath("$.failureReason").value("Insufficient funds (simulated)"));

        var columns = jdbcTemplate.queryForMap(
                "SELECT failure_reason, failure_details FROM payments WHERE id = ?",
                UUID.fromString(id));

        assertThat(columns.get("failure_reason"))
                .isEqualTo("Insufficient funds (simulated)");
        assertThat(columns.get("failure_details"))
                .isEqualTo("Insufficient funds (simulated)");
    }

    // ---------- history / pagination ----------

    @Test
    void paymentHistory_isPaginatedNewestFirstAndFilterable() throws Exception {
        String first = createPayment("ACC100001", "ACC200002", "1.00", "USD");
        createPayment("ACC100001", "ACC200002", "2.00", "USD");
        String third = createPayment("ACC100001", "ACC200002", "3.00", "USD");

        mockMvc.perform(patch(BASE + "/" + first + "/status").with(authenticatedJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get(BASE).with(authenticatedJwt()).param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].paymentId").value(third))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        mockMvc.perform(get(BASE).with(authenticatedJwt()).param("page", "1").param("size", "2"))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(get(BASE).with(authenticatedJwt()).param("status", "COMPLETED"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].paymentId").value(first));

        mockMvc.perform(get(BASE).with(authenticatedJwt()).param("status", "PENDING"))
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get(BASE).with(authenticatedJwt()).param("status", "FAILED"))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    // ---------- error handling ----------

    @Test
    void unknownPayment_returns404InCommonErrorFormat() throws Exception {
        UUID unknown = UUID.randomUUID();
        mockMvc.perform(get(BASE + "/" + unknown).with(authenticatedJwt()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Payment not found: " + unknown));
    }

    @Test
    void invalidRequest_returns400WithViolationsAndNothingIsStored() throws Exception {
        mockMvc.perform(post(BASE).with(authenticatedJwt()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"senderAccount\":\"ACC100001\",\"receiverAccount\":\"ACC200002\","
                                + "\"amount\":-10,\"currency\":\"USD\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations[?(@.field=='amount')]").exists());

        assertThat(paymentRepository.count()).isZero();
    }

    @Test
    void sameSenderAndReceiver_returns400() throws Exception {
        mockMvc.perform(post(BASE).with(authenticatedJwt()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"senderAccount\":\"ACC100001\",\"receiverAccount\":\"ACC100001\","
                                + "\"amount\":10,\"currency\":\"USD\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("senderAccount and receiverAccount must be different"));
    }

    @Test
    void unsupportedCurrencyCode_returns400() throws Exception {
        mockMvc.perform(post(BASE).with(authenticatedJwt()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"senderAccount\":\"ACC100001\",\"receiverAccount\":\"ACC200002\","
                                + "\"amount\":10,\"currency\":\"ZZZ\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unsupported currency code: ZZZ"));
    }
    @Test
    void prometheusEndpoint_exposesApplicationMetrics() throws Exception {
        HttpResponse<String> response =
                managementGet("/actuator/prometheus");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("jvm_memory_used_bytes");
        assertThat(response.body()).contains("process_uptime_seconds");
    }
}
