package com.captureanywhere.hub.adapters.out.crm.salesforce;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.absent;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.jsonResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import com.captureanywhere.hub.domain.model.CrmConnection;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

/** WireMock plays Salesforce. */
@ExtendWith(OutputCaptureExtension.class)
class SalesforceClientTest {

    private static final String TOKEN = "/services/oauth2/token";
    private static final String API = "/services/data";
    private static final String SECRET = "s3cret+&=value";

    @RegisterExtension
    static final WireMockExtension WIREMOCK = WireMockExtension.newInstance().build();

    private final SalesforceClient salesforce = new SalesforceClient(Duration.ofMillis(300), Duration.ofMinutes(1));

    private CrmConnection connection;

    @BeforeEach
    void connect() {
        connection = new CrmConnection(WIREMOCK.baseUrl(), "client-id", SECRET);
        WIREMOCK.stubFor(get(API).willReturn(okJson("\"done\"")));
    }

    @Test
    @DisplayName("TC-35-01 the token is requested with the client credentials flow, then sent with each call")
    void requestsAToken() {
        answerTokens("token-1");

        assertThat(callTheApi()).isEqualTo("\"done\"");

        WIREMOCK.verify(postRequestedFor(urlEqualTo(TOKEN))
                .withHeader("Content-Type", equalTo("application/x-www-form-urlencoded"))
                .withFormParam("grant_type", equalTo("client_credentials"))
                .withFormParam("client_id", equalTo("client-id"))
                .withFormParam("client_secret", equalTo(SECRET))
                .withHeader("Transfer-Encoding", absent()));
        WIREMOCK.verify(getRequestedFor(urlEqualTo(API)).withHeader("Authorization", equalTo("Bearer token-1")));
    }

    @Test
    @DisplayName("TC-35-03 two calls use the same token")
    void keepsTheToken() {
        answerTokens("token-1");

        callTheApi();
        callTheApi();

        assertTokenRequests(1);
    }

    @Test
    @DisplayName("TC-35-04 an expired token is renewed and the call made again")
    void renewsAnExpiredToken() {
        answerTokens("token-1", "token-2");
        WIREMOCK.stubFor(get(API).withHeader("Authorization", equalTo("Bearer token-1")).willReturn(invalidSession()));

        assertThat(callTheApi()).isEqualTo("\"done\"");
        assertThat(callTheApi()).isEqualTo("\"done\"");

        assertTokenRequests(2);
    }

    @Test
    @DisplayName("TC-35-05 when the new token is refused too, the hub stops instead of asking again and again")
    void stopsAfterASecondRefusal() {
        answerTokens("token-1", "token-2");
        WIREMOCK.stubFor(get(API).willReturn(invalidSession()));

        for (int i = 0; i < 2; i++) {
            assertThatExceptionOfType(SalesforceAccessDeniedException.class).isThrownBy(this::callTheApi);
        }

        WIREMOCK.verify(2, getRequestedFor(urlEqualTo(API)));
        assertTokenRequests(2);
    }

    @Test
    @DisplayName("TC-35-10 wrong credentials are refused with the reason of Salesforce, and not sent for each capture")
    void explainsARefusal() {
        refuseTokens();

        for (int i = 0; i < 2; i++) {
            assertThatExceptionOfType(SalesforceAccessDeniedException.class)
                    .isThrownBy(this::callTheApi)
                    .withMessage("Salesforce refuses the hub: invalid_client (invalid client credentials)");
        }

        assertTokenRequests(1);
    }

    @Test
    @DisplayName("after a while, refused credentials are tried again")
    void triesAgainLater() {
        SalesforceClient impatient = new SalesforceClient(Duration.ofSeconds(1), Duration.ZERO);
        refuseTokens();
        assertThatExceptionOfType(SalesforceAccessDeniedException.class)
                .isThrownBy(() -> impatient.checkAccess(connection));

        answerTokens("token-1");

        impatient.checkAccess(connection);
    }

    @Test
    @DisplayName("TC-35-12 no answer or a 5xx is a temporary error: the next call asks for a token again")
    void letsTemporaryErrorsThrough() {
        WIREMOCK.stubFor(post(TOKEN).willReturn(serverError()));
        assertThatExceptionOfType(HttpServerErrorException.class).isThrownBy(this::callTheApi);

        WIREMOCK.stubFor(post(TOKEN).willReturn(aResponse().withFixedDelay(2000)));
        assertThatExceptionOfType(ResourceAccessException.class).isThrownBy(this::callTheApi);

        answerTokens("token-1");
        assertThat(callTheApi()).isEqualTo("\"done\"");
    }

    @Test
    @DisplayName("TC-35-13 neither the secret nor the token is in the logs, even at the DEBUG level")
    void hidesTheSecrets(CapturedOutput logs) {
        Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        Level level = root.getLevel();
        root.setLevel(Level.DEBUG);
        try {
            answerTokens("token-1");
            callTheApi();
        } finally {
            root.setLevel(level);
        }

        assertThat(logs).contains("Writing [").doesNotContain("s3cret", "token-1");
    }

    private String callTheApi() {
        return salesforce.call(connection, api -> api.get().uri(API).retrieve().body(String.class));
    }

    /** The first request gets the first token, the next one the second... */
    private static void answerTokens(String... tokens) {
        String state = Scenario.STARTED;
        for (String token : tokens) {
            WIREMOCK.stubFor(post(TOKEN).inScenario("tokens").whenScenarioStateIs(state).willSetStateTo(token)
                    .willReturn(okJson("{\"access_token\": \"" + token + "\", \"token_type\": \"Bearer\"}")));
            state = token;
        }
    }

    private static void refuseTokens() {
        WIREMOCK.stubFor(post(TOKEN).willReturn(jsonResponse(
                "{\"error\": \"invalid_client\", \"error_description\": \"invalid client credentials\"}", 400)));
    }

    private static ResponseDefinitionBuilder invalidSession() {
        return jsonResponse("[{\"errorCode\": \"INVALID_SESSION_ID\", \"message\": \"Session expired\"}]", 401);
    }

    private static void assertTokenRequests(int count) {
        WIREMOCK.verify(count, postRequestedFor(urlEqualTo(TOKEN)));
    }
}
