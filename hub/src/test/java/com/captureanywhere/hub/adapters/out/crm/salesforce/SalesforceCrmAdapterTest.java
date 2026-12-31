package com.captureanywhere.hub.adapters.out.crm.salesforce;

import static com.github.tomakehurst.wiremock.client.WireMock.jsonResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.patch;
import static com.github.tomakehurst.wiremock.client.WireMock.patchRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import com.captureanywhere.hub.domain.model.Answer;
import com.captureanywhere.hub.domain.model.Capture;
import com.captureanywhere.hub.domain.model.CaptureSource;
import com.captureanywhere.hub.domain.model.CaptureStatus;
import com.captureanywhere.hub.domain.model.CaptureType;
import com.captureanywhere.hub.domain.model.Consent;
import com.captureanywhere.hub.domain.model.Contact;
import com.captureanywhere.hub.domain.model.CrmConnection;
import com.captureanywhere.hub.domain.model.DeliveryResult;
import com.captureanywhere.hub.domain.model.DeliveryResult.Delivered;
import com.captureanywhere.hub.domain.model.DeliveryResult.Rejected;
import com.captureanywhere.hub.domain.model.DeliveryResult.Retry;
import com.captureanywhere.hub.domain.model.ErrorReason;
import com.captureanywhere.hub.domain.model.Event;
import com.captureanywhere.hub.domain.model.FieldError;
import com.captureanywhere.hub.domain.model.FieldErrorCode;
import com.captureanywhere.hub.domain.model.Qualification;
import com.captureanywhere.hub.domain.model.Rating;
import com.captureanywhere.hub.domain.model.Scanner;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** WireMock plays Salesforce. */
@ExtendWith(OutputCaptureExtension.class)
class SalesforceCrmAdapterTest {

    private static final String UPSERT =
            "/services/data/v68.0/composite/sobjects/Lead_Capture__c/Client_Capture_Id__c";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @RegisterExtension
    static final WireMockExtension WIREMOCK = WireMockExtension.newInstance().build();

    private final SalesforceCrmAdapter adapter = new SalesforceCrmAdapter(
            new SalesforceClient(Duration.ofMillis(500), Duration.ofMinutes(1)), JSON);

    private CrmConnection connection;

    @BeforeEach
    void connect() {
        connection = new CrmConnection(WIREMOCK.baseUrl(), "client-id", "secret");
        WIREMOCK.stubFor(post("/services/oauth2/token").willReturn(okJson("{\"access_token\": \"a-token\"}")));
    }

    static Stream<List<Integer>> batches() {
        return Stream.of(List.of(1), List.of(199), List.of(200), List.of(200, 1), List.of(200, 50),
                List.of(200, 200), List.of(200, 200, 1));
    }

    @ParameterizedTest(name = "TC-37-02 to TC-37-07 the captures are sent in requests of {0}")
    @MethodSource("batches")
    void splitsTheCaptures(List<Integer> sizes) {
        answer(sizes.stream().map(size -> okJson(accepted(size))).toArray(ResponseDefinitionBuilder[]::new));
        List<Capture> captures = captures(sizes.stream().mapToInt(Integer::intValue).sum());

        List<DeliveryResult> results = adapter.deliver(connection, captures);

        assertThat(requests()).extracting(request -> request.get("records").size()).isEqualTo(sizes);
        assertThat(results).hasSameSizeAs(captures).allMatch(Delivered.class::isInstance);
        assertThat(results).extracting(DeliveryResult::clientCaptureId)
                .isEqualTo(captures.stream().map(Capture::clientCaptureId).toList());
    }

    @Test
    @DisplayName("TC-37-01 without a capture, nothing is sent")
    void sendsNothing() {
        assertThat(adapter.deliver(connection, List.of())).isEmpty();
        assertThat(WIREMOCK.getAllServeEvents()).isEmpty();
    }

    @Test
    @DisplayName("TC-37-08 a lead fills the fields of Lead_Capture__c")
    void writesALead() {
        answer(okJson(accepted(1)));
        Capture lead = lead();

        adapter.deliver(connection, List.of(lead));

        assertThat(requests().getFirst()).isEqualTo(JSON.readTree("""
                {"allOrNone": false, "records": [{
                  "attributes": {"type": "Lead_Capture__c"},
                  "Client_Capture_Id__c": "%s",
                  "Capture_Type__c": "LEAD", "Source_Format__c": "QR_VCARD",
                  "Captured_At__c": "2027-01-20T10:30:00Z",
                  "Event_Id__c": "%s", "Event_Name__c": "Roadshow Abidjan", "Scanner_Name__c": "Awa",
                  "First_Name__c": "Jane", "Last_Name__c": "Doe", "Company__c": "Northwind Labs",
                  "Job_Title__c": null, "Email__c": "jane.doe@example.com", "Phone__c": "+1 202 555 0143",
                  "Rating__c": "HOT", "Answers__c": "BUDGET=YES; TIMELINE=THIS_QUARTER", "Notes__c": "Wants a demo",
                  "Consent__c": true, "Consent_At__c": "2027-01-20T10:30:20Z", "Consent_Version__c": "2027-01"
                }]}""".formatted(lead.clientCaptureId(), lead.event().id())));
    }

    @Test
    @DisplayName("TC-37-08 a check-in has no rating and no consent: the question was not asked")
    void writesACheckIn() {
        answer(okJson(accepted(1)));

        adapter.deliver(connection, captures(1));

        JsonNode record = requests().getFirst().get("records").get(0);
        assertThat(record.get("Capture_Type__c").asString()).isEqualTo("CHECK_IN");
        assertThat(record.get("Consent__c").asBoolean()).isFalse();
        assertThat(List.of("Consent_At__c", "Consent_Version__c", "Rating__c", "Answers__c"))
                .allMatch(field -> record.get(field).isNull());
    }

    @Test
    @DisplayName("TC-37-10, TC-37-15 one refused capture does not block the 199 others, and its message stays out of the logs")
    void refusesOneCapture(CapturedOutput logs) {
        String refusal = """
                {"success": false, "errors": [{"statusCode": "INVALID_EMAIL_ADDRESS",
                 "message": "Email: invalid email address: jane.doe@example.com", "fields": ["Email__c"]}]}""";
        answer(okJson(IntStream.range(0, 200).mapToObj(i -> i == 56 ? refusal : accepted("a%d".formatted(i)))
                .collect(Collectors.joining(",", "[", "]"))));
        List<Capture> captures = captures(200);

        List<DeliveryResult> results = adapter.deliver(connection, captures);

        UUID refused = captures.get(56).clientCaptureId();
        assertThat(results.get(56)).isEqualTo(new Rejected(refused, ErrorReason.INVALID_DATA,
                "INVALID_EMAIL_ADDRESS: Email: invalid email address: jane.doe@example.com",
                List.of(new FieldError("contact.email", FieldErrorCode.REFUSED_BY_CRM))));
        assertThat(results.get(57)).isEqualTo(new Delivered(captures.get(57).clientCaptureId(), "a57"));
        assertThat(results).filteredOn(Delivered.class::isInstance).hasSize(199);
        assertThat(logs).contains(refused + ": INVALID_EMAIL_ADDRESS").doesNotContain("jane.doe");
    }

    @Test
    @DisplayName("TC-37-11 when a whole batch is refused, the next one is still sent")
    void goesOnAfterRefusals() {
        String refusal = """
                {"success": false, "errors": [{"statusCode": "FIELD_CUSTOM_VALIDATION_EXCEPTION",
                 "message": "Company is required", "fields": []}]}""";
        answer(okJson(Stream.generate(() -> refusal).limit(200).collect(Collectors.joining(",", "[", "]"))),
                okJson(accepted(1)));

        List<DeliveryResult> results = adapter.deliver(connection, captures(201));

        assertThat(results.subList(0, 200)).allMatch(Rejected.class::isInstance);
        assertThat(results.get(200)).isInstanceOf(Delivered.class);
    }

    @ParameterizedTest(name = "a capture refused with {0} waits; administrator alerted at once: {1}")
    @CsvSource({
        "UNABLE_TO_LOCK_ROW, false",
        "CANNOT_EXECUTE_FLOW_TRIGGER, false",
        "INSUFFICIENT_ACCESS_OR_READONLY, true",
        "INVALID_FIELD_FOR_INSERT_UPDATE, true",
        "INVALID_TYPE, true",
        "CANNOT_INSERT_UPDATE_ACTIVATE_ENTITY, true"
    })
    void keepsGoodData(String statusCode, boolean accessRefused) {
        answer(okJson("""
                [{"success": false, "errors": [{"statusCode": "%s", "message": "a message", "fields": []}]}]"""
                .formatted(statusCode)));
        List<Capture> captures = captures(1);

        assertThat(adapter.deliver(connection, captures)).containsExactly(
                new Retry(captures.getFirst().clientCaptureId(), statusCode + ": a message", accessRefused));
    }

    @ParameterizedTest(name = "TC-37-12 after HTTP {0} {1}, every capture waits; administrator alerted at once: {2}")
    @CsvSource({
        "503, SERVER_UNAVAILABLE, false",
        "403, REQUEST_LIMIT_EXCEEDED, false",
        "403, API_DISABLED_FOR_ORG, true",
        "404, NOT_FOUND, true"
    })
    void waitsWhenTheRequestFails(int status, String errorCode, boolean accessRefused) {
        answer(jsonResponse("[{\"errorCode\": \"%s\", \"message\": \"a message\"}]".formatted(errorCode), status));

        List<DeliveryResult> results = adapter.deliver(connection, captures(250));

        assertThat(results).hasSize(250)
                .allMatch(result -> result instanceof Retry retry && retry.accessRefused() == accessRefused);
        assertThat(requests()).as("the second batch is not sent").hasSize(1);
    }

    @Test
    @DisplayName("TC-37-12 when Salesforce does not answer, the captures wait")
    void waitsAfterATimeout() {
        answer(okJson(accepted(1)).withFixedDelay(2000));

        assertThat(adapter.deliver(connection, captures(1)))
                .allMatch(result -> result instanceof Retry retry && !retry.accessRefused());
    }

    @Test
    @DisplayName("TC-35-08 without a connection or with a wrong secret, the captures wait and the administrator is alerted")
    void waitsWithoutAccess() {
        assertThat(adapter.deliver(null, captures(1)))
                .allMatch(result -> result instanceof Retry retry && retry.accessRefused());

        WIREMOCK.stubFor(post("/services/oauth2/token").willReturn(jsonResponse(
                "{\"error\": \"invalid_client\", \"error_description\": \"invalid client credentials\"}", 400)));
        assertThat(adapter.deliver(connection, captures(1)))
                .allMatch(result -> result instanceof Retry retry && retry.accessRefused());
    }

    @Test
    @DisplayName("the contact is not in the logs, even at the DEBUG level")
    void logsNoContact(CapturedOutput logs) {
        Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        Level level = root.getLevel();
        root.setLevel(Level.DEBUG);
        try {
            answer(okJson(accepted(1)));
            adapter.deliver(connection, List.of(lead()));
        } finally {
            root.setLevel(level);
        }

        assertThat(logs).contains("Writing [").doesNotContain("jane.doe", "555 0143");
    }

    /** One answer per request, in this order. */
    private static void answer(ResponseDefinitionBuilder... answers) {
        for (int i = 0; i < answers.length; i++) {
            WIREMOCK.stubFor(patch(UPSERT).inScenario("batches")
                    .whenScenarioStateIs(i == 0 ? Scenario.STARTED : "request " + i)
                    .willSetStateTo("request " + (i + 1))
                    .willReturn(answers[i]));
        }
    }

    private static String accepted(int count) {
        return IntStream.range(0, count).mapToObj(i -> accepted("a%d".formatted(i)))
                .collect(Collectors.joining(",", "[", "]"));
    }

    private static String accepted(String id) {
        return "{\"id\": \"%s\", \"success\": true, \"errors\": [], \"created\": true}".formatted(id);
    }

    private static List<JsonNode> requests() {
        return WIREMOCK.findAll(patchRequestedFor(urlEqualTo(UPSERT))).stream()
                .map(request -> JSON.readTree(request.getBodyAsString()))
                .toList();
    }

    private static List<Capture> captures(int count) {
        Contact contact = new Contact("Ama", "Owusu", null, null, "ama.owusu@example.com", null);
        return IntStream.range(0, count)
                .mapToObj(i -> new Capture(UUID.randomUUID(), new Event(UUID.randomUUID(), "Open day Lomé"),
                        new Scanner(UUID.randomUUID(), "Kofi"), CaptureType.CHECK_IN, CaptureSource.MANUAL,
                        Instant.parse("2027-01-20T08:05:00Z"), contact, null, null, CaptureStatus.RECEIVED))
                .toList();
    }

    private static Capture lead() {
        return new Capture(UUID.randomUUID(), new Event(UUID.randomUUID(), "Roadshow Abidjan"),
                new Scanner(UUID.randomUUID(), "Awa"), CaptureType.LEAD, CaptureSource.QR_VCARD,
                Instant.parse("2027-01-20T10:30:00Z"),
                new Contact("Jane", "Doe", "Northwind Labs", null, "jane.doe@example.com", "+1 202 555 0143"),
                new Qualification(Rating.HOT,
                        List.of(new Answer("BUDGET", "YES"), new Answer("TIMELINE", "THIS_QUARTER")), "Wants a demo"),
                new Consent(true, "2027-01", Instant.parse("2027-01-20T10:30:20Z")),
                CaptureStatus.RECEIVED);
    }
}
