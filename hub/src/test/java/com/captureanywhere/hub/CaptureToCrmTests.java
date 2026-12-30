package com.captureanywhere.hub;

import static com.github.tomakehurst.wiremock.client.WireMock.jsonResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.patch;
import static com.github.tomakehurst.wiremock.client.WireMock.patchRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.captureanywhere.hub.adapters.in.rest.SignedInScanner;
import com.captureanywhere.hub.application.DeliverCaptures;
import com.captureanywhere.hub.domain.model.CrmConnection;
import com.captureanywhere.hub.domain.model.CrmType;
import com.captureanywhere.hub.domain.model.Event;
import com.captureanywhere.hub.domain.port.CrmConnectionRepository;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;

/** The whole path: a phone, the hub, PostgreSQL and Salesforce, played by WireMock. */
@IntegrationTest
class CaptureToCrmTests {

    private static final String UPSERT =
            "/services/data/v68.0/composite/sobjects/Lead_Capture__c/Client_Capture_Id__c";
    private static final String ACCEPTED = "[{\"id\": \"a0k1\", \"success\": true, \"errors\": [], \"created\": true}]";

    @RegisterExtension
    static final WireMockExtension SALESFORCE = WireMockExtension.newInstance().build();

    @Autowired
    private MockMvc mvc;

    @Autowired
    private DeliverCaptures deliverCaptures;

    @Autowired
    private CrmConnectionRepository connections;

    @Autowired
    private JdbcClient jdbc;

    private final UUID id = UUID.randomUUID();
    private UUID organisationId;
    private SignedInScanner scanner;

    @BeforeEach
    void connectSalesforce() {
        jdbc.sql("DELETE FROM outbox").update();
        TestData data = new TestData(jdbc);
        organisationId = data.organisation();
        Event event = data.event(organisationId, "Roadshow Abidjan");
        scanner = new SignedInScanner(event, data.scanner(event, "Awa"));
        connect("secret");
        SALESFORCE.stubFor(WireMock.post("/services/oauth2/token").willReturn(okJson("{\"access_token\": \"t\"}")));
        SALESFORCE.stubFor(patch(UPSERT).willReturn(okJson(ACCEPTED)));
    }

    @Test
    @DisplayName("TC-31-03 when the answer is lost, the phone sends again and Salesforce receives the capture once")
    void survivesALostAnswer() throws Exception {
        send("jane.doe@example.com");
        assertThat(send("jane.doe@example.com")).contains("RECEIVED");

        deliverCaptures.deliverDue();

        assertThat(status()).contains("IN_CRM");
        assertUpserts(1);
        assertThat(jdbc.sql("SELECT crm_record_id FROM capture WHERE client_capture_id = ?")
                .param(id).query(String.class).list()).containsExactly("a0k1");
    }

    @Test
    @DisplayName("TC-31-05, TC-31-06 after the delivery, an identical resend is not sent and an edit goes to the same record")
    void sendsOnlyTheEdit() throws Exception {
        send("jane.doe@example.com");
        deliverCaptures.deliverDue();

        assertThat(send("jane.doe@example.com")).contains("IN_CRM");
        deliverCaptures.deliverDue();
        assertUpserts(1);

        assertThat(send("jane@example.com")).contains("RECEIVED");
        deliverCaptures.deliverDue();
        assertThat(status()).contains("IN_CRM");
        assertUpserts(2);
    }

    @Test
    @DisplayName("TC-31-07 a capture refused by Salesforce is corrected on the phone, then delivered")
    void deliversACorrection() throws Exception {
        SALESFORCE.stubFor(patch(UPSERT).willReturn(okJson("""
                [{"success": false, "errors": [{"statusCode": "INVALID_EMAIL_ADDRESS",
                  "message": "Email: invalid email address", "fields": ["Email__c"]}]}]""")));
        send("jane.doe@example.com");
        deliverCaptures.deliverDue();
        assertThat(status()).contains("ERROR", "INVALID_DATA", "contact.email", "REFUSED_BY_CRM");

        SALESFORCE.stubFor(patch(UPSERT).willReturn(okJson(ACCEPTED)));
        assertThat(send("jane@example.com")).contains("RECEIVED");
        deliverCaptures.deliverDue();

        assertThat(status()).contains("IN_CRM");
    }

    @Test
    @DisplayName("TC-35-08 captures received with a wrong secret are delivered after its correction")
    void deliversAfterTheCorrectionOfTheSecret() throws Exception {
        SALESFORCE.stubFor(WireMock.post("/services/oauth2/token")
                .withFormParam("client_secret", equalTo("wrong-secret"))
                .willReturn(jsonResponse("{\"error\": \"invalid_client\"}", 400)));
        connect("wrong-secret");
        send("jane.doe@example.com");
        deliverCaptures.deliverDue();
        assertThat(status()).contains("RECEIVED");

        connect("secret");
        jdbc.sql("UPDATE outbox SET next_attempt_at = now()").update(); // one minute later
        deliverCaptures.deliverDue();

        assertThat(status()).contains("IN_CRM");
    }

    private void connect(String secret) {
        connections.save(organisationId, CrmType.SALESFORCE,
                new CrmConnection(SALESFORCE.baseUrl(), "client-id", secret));
    }

    private String send(String email) throws Exception {
        return call("/api/v1/captures", """
                {"captures": [{"clientCaptureId": "%s", "type": "CHECK_IN", "source": "MANUAL",
                  "capturedAt": "2027-01-20T08:05:00Z",
                  "contact": {"firstName": "Jane", "lastName": "Doe", "email": "%s"}}]}
                """.formatted(id, email));
    }

    private String status() throws Exception {
        return call("/api/v1/captures/statuses", "{\"clientCaptureIds\": [\"%s\"]}".formatted(id));
    }

    private String call(String address, String body) throws Exception {
        return mvc.perform(post(address)
                        .with(authentication(new TestingAuthenticationToken(scanner, null, SignedInScanner.AUTHORITY)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn().getResponse().getContentAsString();
    }

    private void assertUpserts(int count) {
        SALESFORCE.verify(count, patchRequestedFor(urlEqualTo(UPSERT))
                .withRequestBody(matchingJsonPath("$.records[0].Client_Capture_Id__c", equalTo(id.toString()))));
    }
}
