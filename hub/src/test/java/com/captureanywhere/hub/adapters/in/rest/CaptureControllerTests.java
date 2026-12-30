package com.captureanywhere.hub.adapters.in.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.captureanywhere.hub.IntegrationTest;
import com.captureanywhere.hub.TestData;
import com.captureanywhere.hub.domain.model.CaptureStatus;
import com.captureanywhere.hub.domain.model.CaptureType;
import com.captureanywhere.hub.domain.model.Event;
import com.captureanywhere.hub.domain.model.Scanner;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.assertj.core.util.Throwables;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
@ExtendWith(OutputCaptureExtension.class)
class CaptureControllerTests {

    private static final String CAPTURES = "/api/v1/captures";
    private static final String STATUSES = "/api/v1/captures/statuses";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    private TestData data;
    private Event event;
    private Scanner scanner;

    @BeforeEach
    void createEvent() {
        data = new TestData(jdbc);
        event = data.event(data.organisation(), "Roadshow Abidjan");
        scanner = data.scanner(event, "Awa");
    }

    @Test
    @DisplayName("TC-31-13 an invalid capture is refused alone, and the results keep the order of the request")
    void answersInTheOrderOfTheRequest() throws Exception {
        UUID first = UUID.randomUUID();
        UUID refused = UUID.randomUUID();
        UUID last = UUID.randomUUID();

        send(lead(first, "jane.doe@example.com"), lead(refused, "jane.doe"), "{}", lead(last, "ama@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(4))
                .andExpect(jsonPath("$.results[2].index").value(2))
                .andExpect(jsonPath("$.results[2].clientCaptureId").doesNotExist())
                .andExpect(jsonPath("$.results[2].errors[0].field").value("clientCaptureId"))
                .andExpect(jsonPath("$.results[3].index").value(3))
                .andExpect(jsonPath("$.results[3].clientCaptureId").value(last.toString()))
                .andExpect(jsonPath("$.results[3].status").value("RECEIVED"));
        assertThat(savedIds()).containsExactlyInAnyOrder(first, last);
    }

    @Test
    @DisplayName("the answer holds the fields of the contract and nothing else")
    void writesTheContract() throws Exception {
        UUID saved = UUID.randomUUID();
        UUID refused = UUID.randomUUID();

        send(lead(saved, "jane.doe@example.com"), lead(refused, "jane.doe")).andExpect(content().json("""
                {"results": [
                  {"index": 0, "clientCaptureId": "%s", "status": "RECEIVED"},
                  {"index": 1, "clientCaptureId": "%s", "status": "ERROR", "reason": "INVALID_DATA",
                   "errors": [{"field": "contact.email", "code": "INVALID_FORMAT"}]}
                ]}""".formatted(saved, refused), JsonCompareMode.STRICT));
    }

    @ParameterizedTest(name = "TC-31-15, TC-31-28, TC-31-29 {1} to {0} is refused: {2}")
    @CsvSource(delimiter = '|', textBlock = """
            /api/v1/captures          | {"captures": []}              | EMPTY_BATCH
            /api/v1/captures          | {}                            | EMPTY_BATCH
            /api/v1/captures          | {"captures": "a text"}        | INVALID_REQUEST
            /api/v1/captures/statuses | {"clientCaptureIds": []}      | EMPTY_BATCH
            /api/v1/captures/statuses | {"clientCaptureIds": ["abc"]} | INVALID_REQUEST
            """)
    void refusesAnUnreadableRequest(String address, String body, String code) throws Exception {
        call(address, body)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value(code));
    }

    @Test
    @DisplayName("TC-31-16 200 captures are accepted, 201 are refused and nothing is saved")
    void limitsTheBatch() throws Exception {
        send(leads(201))
                .andExpect(status().isContentTooLarge())
                .andExpect(jsonPath("$.code").value("BATCH_TOO_LARGE"));
        assertThat(savedIds()).isEmpty();

        send(leads(200)).andExpect(status().isOk()).andExpect(jsonPath("$.results.length()").value(200));
        assertThat(savedIds()).hasSize(200);
    }

    @Test
    @DisplayName("TC-31-25 each capture gives its status, with its delivery time or its reason")
    void readsTheStatuses() throws Exception {
        UUID received = capture(CaptureStatus.RECEIVED, "error = NULL");
        UUID inCrm = capture(CaptureStatus.IN_CRM, "delivered_at = '2027-01-20T10:31:04Z'");
        UUID toExport = capture(CaptureStatus.READY_TO_EXPORT, "delivered_at = '2027-01-20T10:32:00Z'");
        UUID refused = capture(CaptureStatus.ERROR,
                "error_details = '[{\"field\": \"contact.email\", \"code\": \"REFUSED_BY_CRM\"}]'");

        readStatuses(received, inCrm, toExport, refused).andExpect(status().isOk()).andExpect(content().json("""
                {"captures": [
                  {"clientCaptureId": "%s", "status": "RECEIVED"},
                  {"clientCaptureId": "%s", "status": "IN_CRM", "deliveredAt": "2027-01-20T10:31:04Z"},
                  {"clientCaptureId": "%s", "status": "READY_TO_EXPORT", "deliveredAt": "2027-01-20T10:32:00Z"},
                  {"clientCaptureId": "%s", "status": "ERROR", "reason": "INVALID_DATA",
                   "errors": [{"field": "contact.email", "code": "REFUSED_BY_CRM"}]}
                ]}""".formatted(received, inCrm, toExport, refused), JsonCompareMode.LENIENT))
                .andExpect(jsonPath("$.captures[0].index").doesNotExist());
    }

    @Test
    @DisplayName("TC-31-26, TC-31-27 an unknown id and a capture of another event are left out")
    void hidesUnknownCaptures() throws Exception {
        UUID known = capture(CaptureStatus.RECEIVED, "error = NULL");
        Event otherEvent = data.event(data.organisation(), "Open day Lomé");
        UUID other = data.capture(otherEvent, data.scanner(otherEvent, "Kofi"), CaptureType.LEAD, CaptureStatus.IN_CRM);

        readStatuses(known, UUID.randomUUID(), other)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.captures.length()").value(1))
                .andExpect(jsonPath("$.captures[0].clientCaptureId").value(known.toString()));
    }

    @Test
    @DisplayName("TC-31-28 1 and 200 ids are accepted, 201 are refused")
    void limitsTheStatusRequest() throws Exception {
        readStatuses(ids(1)).andExpect(status().isOk()).andExpect(content().json("{\"captures\": []}"));
        readStatuses(ids(200)).andExpect(status().isOk());
        readStatuses(ids(201))
                .andExpect(status().isContentTooLarge())
                .andExpect(jsonPath("$.code").value("BATCH_TOO_LARGE"));
    }

    @Test
    @DisplayName("TC-31-30 reading the statuses changes nothing")
    void readingChangesNothing() throws Exception {
        UUID id = UUID.randomUUID();
        send(lead(id, "jane.doe@example.com"));
        List<?> before = rows();

        String firstAnswer = readStatuses(id).andReturn().getResponse().getContentAsString();

        assertThat(readStatuses(id).andReturn().getResponse().getContentAsString()).isEqualTo(firstAnswer);
        assertThat(rows()).isEqualTo(before);
    }

    @Test
    @DisplayName("TC-31-18 the logs give the id of a refused capture, never the contact details")
    void logsNoPersonalData(CapturedOutput logs) throws Exception {
        UUID refused = UUID.randomUUID();

        send(lead(UUID.randomUUID(), "jane.doe@example.com"), lead(refused, "jane.doe"));
        call(CAPTURES, "{\"captures\": \"Jane Doe\"}");

        assertThat(logs).contains(refused.toString(), "contact.email");
        assertThat(logs.getAll()).doesNotContain("Jane", "Doe", "jane.doe", "555 0143");
    }

    @Test
    @DisplayName("TC-31-18 an error of PostgreSQL does not quote the row it refused")
    void hidesTheRowInDatabaseErrors() {
        jdbc.sql("ALTER TABLE capture ADD CONSTRAINT refuse_all CHECK (type = 'NONE') NOT VALID").update();

        Throwable error = catchThrowable(() -> send(lead(UUID.randomUUID(), "jane.doe@example.com")));

        assertThat(Throwables.getStackTrace(error))
                .contains("refuse_all")
                .doesNotContain("Jane", "Doe", "jane.doe", "555 0143");
    }

    private ResultActions send(String... captures) throws Exception {
        return call(CAPTURES, "{\"captures\": [" + String.join(",", captures) + "]}");
    }

    private ResultActions readStatuses(UUID... ids) throws Exception {
        return call(STATUSES, Stream.of(ids).map(id -> "\"" + id + "\"")
                .collect(Collectors.joining(",", "{\"clientCaptureIds\": [", "]}")));
    }

    private ResultActions call(String address, String body) throws Exception {
        return mvc.perform(post(address)
                .with(authentication(new TestingAuthenticationToken(
                        new SignedInScanner(event, scanner), null, SignedInScanner.AUTHORITY)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private static String lead(UUID id, String email) {
        return """
                {"clientCaptureId": "%s", "type": "LEAD", "source": "QR_VCARD", "capturedAt": "2027-01-20T10:30:00Z",
                 "contact": {"firstName": "Jane", "lastName": "Doe", "email": "%s", "phone": "+1 202 555 0143"},
                 "consent": {"given": true, "textVersion": "2027-01", "recordedAt": "2027-01-20T10:30:20Z"}}
                """.formatted(id, email);
    }

    private static String[] leads(int count) {
        return Stream.of(ids(count)).map(id -> lead(id, "jane.doe@example.com")).toArray(String[]::new);
    }

    private static UUID[] ids(int count) {
        return Stream.generate(UUID::randomUUID).limit(count).toArray(UUID[]::new);
    }

    private UUID capture(CaptureStatus status, String result) {
        UUID id = data.capture(event, scanner, CaptureType.LEAD, status);
        jdbc.sql("UPDATE capture SET " + result + " WHERE client_capture_id = ?").param(id).update();
        return id;
    }

    private List<UUID> savedIds() {
        return jdbc.sql("SELECT client_capture_id FROM capture WHERE event_id = ?")
                .param(event.id()).query(UUID.class).list();
    }

    private List<?> rows() {
        return jdbc.sql("SELECT c.*, o.* FROM capture c LEFT JOIN outbox o ON o.capture_id = c.id WHERE event_id = ?")
                .param(event.id()).query().listOfRows();
    }
}
