package com.captureanywhere.hub.adapters.out.crm.salesforce;

import static com.github.tomakehurst.wiremock.client.WireMock.jsonResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.captureanywhere.hub.IntegrationTest;
import com.captureanywhere.hub.TestData;
import com.captureanywhere.hub.adapters.in.rest.SignedInScanner;
import com.captureanywhere.hub.domain.model.CrmConnection;
import com.captureanywhere.hub.domain.model.CrmType;
import com.captureanywhere.hub.domain.model.Event;
import com.captureanywhere.hub.domain.port.CrmConnectionRepository;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.health.contributor.Status;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
@ExtendWith(OutputCaptureExtension.class)
class SalesforceHealthTests {

    @RegisterExtension
    static final WireMockExtension WIREMOCK = WireMockExtension.newInstance().build();

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private CrmConnectionRepository connections;

    private TestData data;
    private UUID organisationId;

    @BeforeEach
    void createOrganisation() {
        data = new TestData(jdbc);
        organisationId = data.organisation();
    }

    @Test
    @DisplayName("TC-35-08 the component salesforce is UP with the right secret")
    void isUpWithTheRightSecret() throws Exception {
        connect("right-secret", okJson("{\"access_token\": \"a-token\"}"));

        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.salesforce.status").value("UP"));
    }

    @Test
    @DisplayName("TC-35-06 with a wrong secret, only salesforce is DOWN and the captures are still received")
    void isDownWithAWrongSecret(CapturedOutput logs) throws Exception {
        connect("wrong-secret", jsonResponse(
                "{\"error\": \"invalid_client\", \"error_description\": \"invalid client credentials\"}", 400));

        mvc.perform(get("/actuator/health"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.components.salesforce.status").value("DOWN"))
                .andExpect(jsonPath("$.components.salesforce.details").doesNotExist())
                .andExpect(jsonPath("$.components.db.status").value("UP"));
        // The address watched by Render: a problem in Salesforce never restarts the hub.
        mvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());

        Event event = data.event(organisationId, "Roadshow Abidjan");
        SignedInScanner scanner = new SignedInScanner(event, data.scanner(event, "Awa"));
        mvc.perform(post("/api/v1/captures")
                        .with(authentication(new TestingAuthenticationToken(scanner, null, SignedInScanner.AUTHORITY)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"captures": [{"clientCaptureId": "3f0c1b8e-6a56-4a55-9a0e-0c3d5a1f7b21",
                                  "type": "CHECK_IN", "source": "MANUAL", "capturedAt": "2027-01-20T08:05:00Z",
                                  "contact": {"firstName": "Ama", "lastName": "Owusu", "email": "ama@example.com"}}]}
                                """))
                .andExpect(jsonPath("$.results[0].status").value("RECEIVED"));

        assertThat(logs)
                .contains("Salesforce refuses the hub: invalid_client (invalid client credentials)")
                .doesNotContain("wrong-secret");
    }

    @Test
    @DisplayName("TC-35-07 without the encryption key, salesforce is DOWN and the log says why")
    void isDownWithoutTheEncryptionKey(CapturedOutput logs) {
        CrmConnectionRepository unreadable = mock(CrmConnectionRepository.class);
        when(unreadable.findAll(any())).thenThrow(new IllegalStateException("ENCRYPTION_KEY is missing"));

        assertThat(new SalesforceHealthIndicator(unreadable, new SalesforceClient()).health().getStatus())
                .isEqualTo(Status.DOWN);
        assertThat(logs).contains("Salesforce is not available: ENCRYPTION_KEY is missing");
    }

    private void connect(String secret, ResponseDefinitionBuilder tokenAnswer) {
        WIREMOCK.stubFor(WireMock.post("/services/oauth2/token").willReturn(tokenAnswer));
        connections.save(organisationId, CrmType.SALESFORCE,
                new CrmConnection(WIREMOCK.baseUrl(), "client-id", secret));
    }
}
