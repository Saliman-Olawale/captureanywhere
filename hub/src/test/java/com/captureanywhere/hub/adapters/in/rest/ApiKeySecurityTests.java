package com.captureanywhere.hub.adapters.in.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.captureanywhere.hub.IntegrationTest;
import com.captureanywhere.hub.TestData;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
@ExtendWith(OutputCaptureExtension.class)
class ApiKeySecurityTests {

    /** No controller answers here: 401 means "refused by the security", 404 means "let through". */
    private static final String ANY_ADDRESS = "/any-address";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    private TestData data;
    private UUID organisationId;

    @BeforeEach
    void createOrganisation() {
        data = new TestData(jdbc);
        organisationId = data.organisation();
    }

    @Test
    @DisplayName("TC-40-18 every address is closed by default, except the health check")
    void closedByDefault() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());

        mvc.perform(get(ANY_ADDRESS))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("TC-40-17 a valid key opens the API")
    void acceptsAValidKey() throws Exception {
        String key = data.apiKey(organisationId);

        mvc.perform(get(ANY_ADDRESS).header("X-API-Key", key)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("TC-40-17 an unknown key is refused and never logged")
    void refusesAnUnknownKey(CapturedOutput logs) throws Exception {
        String key = "unknown-" + UUID.randomUUID();

        mvc.perform(get(ANY_ADDRESS).header("X-API-Key", key)).andExpect(status().isUnauthorized());

        assertThat(logs).doesNotContain(key);
    }

    @Test
    @DisplayName("TC-40-17 a revoked key is refused")
    void refusesARevokedKey() throws Exception {
        String key = data.apiKey(organisationId);
        jdbc.sql("UPDATE api_key SET revoked_at = now() WHERE organisation_id = ?").param(organisationId).update();

        mvc.perform(get(ANY_ADDRESS).header("X-API-Key", key)).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest(name = "TC-31-31 {0} is closed without a scanner, even with a valid API key")
    @ValueSource(strings = {"/api/v1/captures", "/api/v1/captures/statuses"})
    void keepsTheCapturesForTheScanners(String address) throws Exception {
        String key = data.apiKey(organisationId);

        mvc.perform(post(address))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        mvc.perform(post(address).header("X-API-Key", key)).andExpect(status().isUnauthorized());
    }
}
