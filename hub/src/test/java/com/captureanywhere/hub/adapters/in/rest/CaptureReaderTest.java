package com.captureanywhere.hub.adapters.in.rest;

import static com.captureanywhere.hub.domain.model.FieldErrorCode.INVALID_FORMAT;
import static com.captureanywhere.hub.domain.model.FieldErrorCode.INVALID_VALUE;
import static com.captureanywhere.hub.domain.model.FieldErrorCode.REQUIRED;
import static com.captureanywhere.hub.domain.model.FieldErrorCode.TOO_LONG;
import static org.assertj.core.api.Assertions.assertThat;

import com.captureanywhere.hub.domain.model.Answer;
import com.captureanywhere.hub.domain.model.Capture;
import com.captureanywhere.hub.domain.model.CaptureSource;
import com.captureanywhere.hub.domain.model.CaptureStatus;
import com.captureanywhere.hub.domain.model.CaptureType;
import com.captureanywhere.hub.domain.model.Consent;
import com.captureanywhere.hub.domain.model.Contact;
import com.captureanywhere.hub.domain.model.Event;
import com.captureanywhere.hub.domain.model.FieldError;
import com.captureanywhere.hub.domain.model.FieldErrorCode;
import com.captureanywhere.hub.domain.model.Qualification;
import com.captureanywhere.hub.domain.model.Rating;
import com.captureanywhere.hub.domain.model.Scanner;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

class CaptureReaderTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Event EVENT = new Event(UUID.randomUUID(), "Roadshow Abidjan");
    private static final Scanner SCANNER = new Scanner(UUID.randomUUID(), "Awa");
    private static final String LEAD = """
            {
              "clientCaptureId": "3f0c1b8e-6a56-4a55-9a0e-0c3d5a1f7b21",
              "type": "LEAD",
              "source": "QR_VCARD",
              "capturedAt": "2027-01-20T10:30:00Z",
              "contact": {"firstName": "Jane", "lastName": "Doe", "company": "Northwind Labs", "jobTitle": "CTO",
                          "email": "Jane.Doe@Example.com", "phone": "+1 202 555 0143"},
              "qualification": {"rating": "HOT", "notes": "Wants a demo",
                                "answers": [{"question": "BUYING_TIMELINE", "answer": "THIS_QUARTER"}]},
              "consent": {"given": true, "textVersion": "2027-01", "recordedAt": "2027-01-20T10:30:20Z"}
            }
            """;

    private final ObjectNode request = (ObjectNode) JSON.readTree(LEAD);

    @Test
    @DisplayName("a valid lead is read, with its email in lower case")
    void readsALead() {
        CaptureReader.Result result = read();

        assertThat(result.errors()).isEmpty();
        assertThat(result.capture()).isEqualTo(new Capture(
                UUID.fromString("3f0c1b8e-6a56-4a55-9a0e-0c3d5a1f7b21"),
                EVENT,
                SCANNER,
                CaptureType.LEAD,
                CaptureSource.QR_VCARD,
                Instant.parse("2027-01-20T10:30:00Z"),
                new Contact("Jane", "Doe", "Northwind Labs", "CTO", "jane.doe@example.com", "+1 202 555 0143"),
                new Qualification(Rating.HOT, List.of(new Answer("BUYING_TIMELINE", "THIS_QUARTER")), "Wants a demo"),
                new Consent(true, "2027-01", Instant.parse("2027-01-20T10:30:20Z")),
                CaptureStatus.RECEIVED));
    }

    @ParameterizedTest(name = "TC-31-13 id {0}: {1}")
    @CsvSource(nullValues = "null", value = {
            "null, REQUIRED", "'', REQUIRED", "abc, INVALID_FORMAT", "1-1-1-1-1, INVALID_FORMAT",
            "{3f0c1b8e-6a56-4a55-9a0e-0c3d5a1f7b21}, INVALID_FORMAT"})
    void refusesAnInvalidId(String id, FieldErrorCode code) {
        set("clientCaptureId", id);

        assertThat(read().clientCaptureId()).isNull();
        assertRefused("clientCaptureId", code);
    }

    @Test
    @DisplayName("TC-31-14 the letter case of an id does not matter")
    void ignoresTheCaseOfAnId() {
        UUID lowerCase = read().clientCaptureId();
        set("clientCaptureId", "3F0C1B8E-6A56-4A55-9A0E-0C3D5A1F7B21");

        assertThat(read().clientCaptureId()).isEqualTo(lowerCase);
    }

    @ParameterizedTest(name = "TC-31-19 {0}: {1} characters accepted, one more refused")
    @CsvSource({"contact.firstName, 40", "contact.lastName, 80", "contact.company, 255", "contact.jobTitle, 128",
            "contact.phone, 40", "qualification.notes, 5000", "consent.textVersion, 40"})
    void checksTheLength(String field, int limit) {
        set(field, "x".repeat(limit));
        assertThat(read().errors()).isEmpty();

        set(field, "x".repeat(limit + 1));
        assertRefused(field, TOO_LONG);
    }

    @Test
    @DisplayName("TC-31-19 contact.email: 80 characters accepted, one more refused")
    void checksTheLengthOfAnEmail() {
        set("contact.email", "x".repeat(68) + "@example.com");
        assertThat(read().errors()).isEmpty();

        set("contact.email", "x".repeat(69) + "@example.com");
        assertRefused("contact.email", TOO_LONG);
    }

    @Test
    @DisplayName("TC-31-20 the spaces at both ends are removed before the length is checked")
    void removesTheSpaces() {
        set("contact.firstName", " " + "x".repeat(40) + " ");

        assertThat(read().capture().contact().firstName()).isEqualTo("x".repeat(40));
    }

    @ParameterizedTest(name = "TC-31-21 {0} is required")
    @ValueSource(strings = {"contact.firstName", "contact.lastName", "contact.email", "type", "source", "capturedAt"})
    void refusesAMissingField(String field) {
        for (String missing : new String[] {null, "", "   "}) {
            set(field, missing);
            assertRefused(field, REQUIRED);
        }
    }

    @ParameterizedTest(name = "TC-31-22 {0}")
    @ValueSource(strings = {"jane", "jane@", "jane@example", "jane doe@example.com", "@example.com", "jane@example."})
    void refusesAMalformedEmail(String email) {
        set("contact.email", email);

        assertRefused("contact.email", INVALID_FORMAT);
    }

    @ParameterizedTest(name = "TC-31-23 {0} = {1}: {2}")
    @CsvSource({"type, VISIT, INVALID_VALUE", "source, FAX, INVALID_VALUE",
            "qualification.rating, BOILING, INVALID_VALUE", "capturedAt, 2027-01-20T10:30:00, INVALID_FORMAT",
            "capturedAt, yesterday, INVALID_FORMAT", "capturedAt, +12027-01-20T10:30:00Z, INVALID_FORMAT"})
    void refusesAnUnknownValueOrDate(String field, String value, FieldErrorCode code) {
        set(field, value);

        assertRefused(field, code);
    }

    @ParameterizedTest(name = "TC-31-24 {0} with consent {1}: accepted = {2}")
    @CsvSource(nullValues = "none", value = {
            "LEAD, true, true", "LEAD, false, true", "LEAD, none, false", "CHECK_IN, none, true"})
    void checksTheConsentByType(String type, Boolean given, boolean accepted) {
        set("type", type);
        if (given == null) {
            request.remove("consent");
        } else {
            ((ObjectNode) request.get("consent")).put("given", given);
        }

        if (accepted) {
            assertThat(read().errors()).isEmpty();
        } else {
            assertRefused("consent", REQUIRED);
        }
    }

    @Test
    @DisplayName("the qualification of a check-in is ignored, even an invalid one")
    void ignoresTheQualificationOfACheckIn() {
        set("type", "CHECK_IN");
        set("qualification.rating", "BOILING");

        assertThat(read().capture().qualification()).isEqualTo(Qualification.NONE);
    }

    @Test
    @DisplayName("every problem is reported at once")
    void reportsEveryProblem() {
        set("type", "VISIT");
        set("contact.firstName", null);
        set("contact.email", "jane");

        assertThat(read().errors()).containsExactlyInAnyOrder(
                new FieldError("type", INVALID_VALUE),
                new FieldError("contact.firstName", REQUIRED),
                new FieldError("contact.email", INVALID_FORMAT));
    }

    @ParameterizedTest(name = "an empty capture is refused without a crash: {0}")
    @NullSource
    @ValueSource(strings = {"{}", "{\"contact\": null, \"qualification\": {\"answers\": [null]}}"})
    void survivesAnEmptyCapture(String json) {
        CaptureRequest empty = json == null ? null : JSON.readValue(json, CaptureRequest.class);

        assertThat(CaptureReader.read(empty, EVENT, SCANNER).errors())
                .contains(new FieldError("clientCaptureId", REQUIRED));
    }

    @Test
    @DisplayName("a character that PostgreSQL cannot store is removed")
    void removesTheNulCharacter() {
        set("contact.company", "Acme\0");

        assertThat(read().capture().contact().company()).isEqualTo("Acme");
    }

    private void assertRefused(String field, FieldErrorCode code) {
        CaptureReader.Result result = read();
        assertThat(result.errors()).containsExactly(new FieldError(field, code));
        assertThat(result.capture()).isNull();
    }

    private CaptureReader.Result read() {
        return CaptureReader.read(JSON.treeToValue(request, CaptureRequest.class), EVENT, SCANNER);
    }

    /** "contact.email" is the field email of the object contact. */
    private void set(String path, String value) {
        int dot = path.indexOf('.');
        ObjectNode parent = dot < 0 ? request : (ObjectNode) request.get(path.substring(0, dot));
        parent.put(path.substring(dot + 1), value);
    }
}
