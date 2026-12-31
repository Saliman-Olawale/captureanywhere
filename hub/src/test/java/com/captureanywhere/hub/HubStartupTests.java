package com.captureanywhere.hub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class HubStartupTests {

    private static final String PASSWORD = "never-in-the-logs";

    // Not static: each test gets its own empty database.
    @Container
    private final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18")
            .withPassword(PASSWORD);

    @Test
    @DisplayName("TC-14-03, TC-40-21 the health endpoint and the API answer 503 when the database stops")
    void healthIsDownWithoutDatabase() throws Exception {
        try (ConfigurableApplicationContext hub = startHub()) {
            assertThat(health(hub).statusCode()).isEqualTo(200);

            postgres.stop();

            HttpResponse<String> response = health(hub);
            assertThat(response.statusCode()).isEqualTo(503);
            assertThat(response.body()).contains("\"status\":\"DOWN\"");

            HttpResponse<String> export = send(request(hub, "/any-address").header("X-API-Key", "any-key"));
            assertThat(export.statusCode()).isEqualTo(503);
            assertThat(export.body()).contains("HUB_UNAVAILABLE");
        }
    }

    @Test
    @DisplayName("TC-14-06 a restart does not apply the migrations again")
    void restartKeepsTheSchema() {
        int before;
        try (ConfigurableApplicationContext hub = startHub()) {
            before = appliedMigrations(hub);
        }
        try (ConfigurableApplicationContext hub = startHub()) {
            assertThat(appliedMigrations(hub)).isEqualTo(before);
        }
    }

    @Test
    @DisplayName("TC-14-07 the hub refuses to start when an applied script was edited")
    void refusesEditedMigration() {
        try (ConfigurableApplicationContext hub = startHub()) {
            // Same effect as editing V1: the stored checksum no longer matches the file.
            hub.getBean(JdbcClient.class)
                    .sql("UPDATE flyway_schema_history SET checksum = checksum + 1 WHERE version = '1'")
                    .update();
        }

        assertThatThrownBy(this::startHub).hasStackTraceContaining("checksum mismatch");
    }

    @Test
    @DisplayName("TC-14-09 the database password is never in the logs")
    void hidesPasswordInLogs(CapturedOutput output) {
        startHub().close();

        assertThat(output.getAll())
                .contains("Successfully applied")
                .doesNotContain(PASSWORD);
    }

    // MockMvc cannot check this: it does not run the second pass that Tomcat makes for an error.
    @Test
    @DisplayName("TC-40-18 an error outside the controllers keeps its own status instead of a 401")
    void keepsTheRealStatusOfAnError() throws Exception {
        try (ConfigurableApplicationContext hub = startHub()) {
            // Spring Security refuses an address with a semicolon before any controller.
            assertThat(send(request(hub, "/any;address")).statusCode()).isEqualTo(400);
        }
    }

    @Test
    @DisplayName("TC-31-31 with the profile dev, a phone without a token can send; the delivery starts by itself")
    void opensTheCapturesForDevelopment() throws Exception {
        try (ConfigurableApplicationContext hub = startHub("dev")) {
            assertThat(sendCapture(hub).body()).contains("\"status\":\"RECEIVED\"");
            // The test organisation has no CRM: its captures become ready to export.
            await().untilAsserted(() -> assertThat(sendCapture(hub).body()).contains("READY_TO_EXPORT"));

            // The hub stops before the end of another delivery.
            hub.getBean(JdbcClient.class).sql("""
                    INSERT INTO outbox (id, capture_id, next_attempt_at)
                    SELECT gen_random_uuid(), id, now() FROM capture
                    """).update();
        }
        // Second start: the test scanner is already in the database, and the delivery goes on without any request.
        try (ConfigurableApplicationContext hub = startHub("dev")) {
            await().untilAsserted(() -> assertThat(hub.getBean(JdbcClient.class)
                    .sql("SELECT count(*) FROM outbox").query(Integer.class).single()).isZero());

            postgres.stop();

            HttpResponse<String> response = sendCapture(hub);
            assertThat(response.statusCode()).isEqualTo(503);
            assertThat(response.body()).contains("HUB_UNAVAILABLE");
        }
    }

    private ConfigurableApplicationContext startHub(String... profiles) {
        return new SpringApplicationBuilder(HubApplication.class).profiles(profiles).run(
                "--server.port=0",
                "--DATABASE_URL=" + postgres.getJdbcUrl(),
                "--DATABASE_USERNAME=" + postgres.getUsername(),
                "--DATABASE_PASSWORD=" + postgres.getPassword(),
                "--spring.datasource.hikari.connection-timeout=1000");
    }

    private static int appliedMigrations(ConfigurableApplicationContext hub) {
        return hub.getBean(Flyway.class).info().applied().length;
    }

    private static HttpResponse<String> health(ConfigurableApplicationContext hub) throws Exception {
        return send(request(hub, "/actuator/health"));
    }

    private static HttpResponse<String> sendCapture(ConfigurableApplicationContext hub) throws Exception {
        return send(request(hub, "/api/v1/captures")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"captures": [{"clientCaptureId": "3f0c1b8e-6a56-4a55-9a0e-0c3d5a1f7b21", "type": "CHECK_IN",
                          "source": "MANUAL", "capturedAt": "2027-01-20T08:05:00Z",
                          "contact": {"firstName": "Ama", "lastName": "Owusu", "email": "ama.owusu@example.com"}}]}
                        """)));
    }

    private static HttpRequest.Builder request(ConfigurableApplicationContext hub, String path) {
        String port = hub.getEnvironment().getProperty("local.server.port");
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    private static HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        }
    }
}
