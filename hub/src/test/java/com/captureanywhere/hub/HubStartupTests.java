package com.captureanywhere.hub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
    @DisplayName("TC-14-03 the health endpoint answers DOWN when the database stops")
    void healthIsDownWithoutDatabase() throws Exception {
        try (ConfigurableApplicationContext hub = startHub()) {
            assertThat(health(hub).statusCode()).isEqualTo(200);

            postgres.stop();

            HttpResponse<String> response = health(hub);
            assertThat(response.statusCode()).isEqualTo(503);
            assertThat(response.body()).contains("\"status\":\"DOWN\"");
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
    @DisplayName("TC-40-17 with a valid key, an error keeps its own status instead of a 401")
    void keepsTheRealStatusOfAnError() throws Exception {
        try (ConfigurableApplicationContext hub = startHub()) {
            TestData data = new TestData(hub.getBean(JdbcClient.class));
            String key = data.apiKey(data.organisation());

            assertThat(send(request(hub, "/any-address").header("X-API-Key", key)).statusCode()).isEqualTo(404);
        }
    }

    private ConfigurableApplicationContext startHub() {
        return new SpringApplicationBuilder(HubApplication.class).run(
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
