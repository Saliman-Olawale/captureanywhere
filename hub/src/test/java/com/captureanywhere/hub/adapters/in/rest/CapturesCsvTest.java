package com.captureanywhere.hub.adapters.in.rest;

import static com.captureanywhere.hub.adapters.in.rest.CsvSeparator.COMMA;
import static org.assertj.core.api.Assertions.assertThat;

import com.captureanywhere.hub.domain.model.Answer;
import com.captureanywhere.hub.domain.model.Capture;
import com.captureanywhere.hub.domain.model.CaptureSource;
import com.captureanywhere.hub.domain.model.CaptureStatus;
import com.captureanywhere.hub.domain.model.CaptureType;
import com.captureanywhere.hub.domain.model.Consent;
import com.captureanywhere.hub.domain.model.Contact;
import com.captureanywhere.hub.domain.model.Event;
import com.captureanywhere.hub.domain.model.Qualification;
import com.captureanywhere.hub.domain.model.Rating;
import com.captureanywhere.hub.domain.model.Scanner;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class CapturesCsvTest {

    private static final List<String> COLUMNS = List.of(
            "clientCaptureId", "type", "status", "capturedAt", "eventName", "scannerName", "source",
            "firstName", "lastName", "company", "jobTitle", "email", "phone", "rating", "answers",
            "notes", "consentGiven", "consentTextVersion", "consentRecordedAt");

    /** Values that break a badly written CSV file: TC-40-04 to TC-40-07. */
    private static final List<String> DIFFICULT_TEXTS = List.of(
            "Acme, Inc.", "Acme; Inc.", "Said \"call me\"", "line 1\nline 2", "line 1\r\nline 2", " spaces ",
            "Kouassi Aké", "Łukasz", "北京", "مرحبا", "🚀");

    @ParameterizedTest(name = "TC-40-01, TC-40-02, TC-40-03 {0} capture(s)")
    @ValueSource(ints = {0, 1, 3})
    void writesTheHeaderThenOneRowPerCapture(int count) throws IOException {
        List<Capture> captures = IntStream.range(0, count).mapToObj(i -> lead("Jane")).toList();

        List<List<String>> rows = parse(CapturesCsv.of(captures, COMMA), COMMA);

        assertThat(rows).hasSize(1 + count);
        assertThat(rows.getFirst()).isEqualTo(COLUMNS);
    }

    @Test
    @DisplayName("TC-40-08 the file starts with the UTF-8 byte order mark")
    void startsWithTheByteOrderMark() {
        assertThat(CapturesCsv.of(List.of(), COMMA)).startsWith(0xEF, 0xBB, 0xBF);
    }

    @Test
    @DisplayName("TC-40-12 every column of a lead")
    void writesEveryColumn() throws IOException {
        Capture lead = lead("Wants a demo");

        assertThat(parse(CapturesCsv.of(List.of(lead), COMMA), COMMA).get(1)).containsExactly(
                lead.clientCaptureId().toString(), "LEAD", "RECEIVED", "2027-01-20T10:30:00Z",
                "Roadshow Abidjan", "Awa", "QR_VCARD",
                "Jane", "Doe", "Northwind Labs", "CTO", "jane.doe@example.com", "+1 202 555 0143",
                "HOT", "BUYING_TIMELINE=THIS_QUARTER; BUDGET=APPROVED", "Wants a demo",
                "true", "2027-01", "2027-01-20T10:30:20Z");
    }

    @Test
    @DisplayName("TC-40-11 a check-in without optional values keeps every column")
    void leavesMissingValuesEmpty() throws IOException {
        Capture checkIn = capture(CaptureType.CHECK_IN,
                new Contact("Jane", "Doe", null, null, "jane.doe@example.com", null), null, null);

        assertThat(parse(CapturesCsv.of(List.of(checkIn), COMMA), COMMA).get(1)).containsExactly(
                checkIn.clientCaptureId().toString(), "CHECK_IN", "RECEIVED", "2027-01-20T10:30:00Z",
                "Roadshow Abidjan", "Awa", "QR_VCARD",
                "Jane", "Doe", "", "", "jane.doe@example.com", "",
                "", "", "",
                "", "", "");
    }

    @ParameterizedTest(name = "TC-40-07, TC-40-15, TC-40-19 fifty captures are read back unchanged ({0})")
    @EnumSource
    void readsBackTheSameValues(CsvSeparator separator) throws IOException {
        List<String> notes = IntStream.range(0, 50)
                .mapToObj(i -> DIFFICULT_TEXTS.get(i % DIFFICULT_TEXTS.size()) + i)
                .toList();

        List<List<String>> rows = parse(
                CapturesCsv.of(notes.stream().map(CapturesCsvTest::lead).toList(), separator), separator);

        assertThat(rows).allSatisfy(row -> assertThat(row).hasSameSizeAs(COLUMNS));
        assertThat(rows.stream().skip(1).map(row -> row.get(COLUMNS.indexOf("notes")))).isEqualTo(notes);
    }

    /** Reads the file with another library: our own code cannot hide its own mistakes. */
    private static List<List<String>> parse(byte[] file, CsvSeparator separator) throws IOException {
        String text = new String(file, StandardCharsets.UTF_8).substring(1); // without the byte order mark
        CSVFormat format = CSVFormat.RFC4180.builder().setDelimiter(separator.character).get();
        try (CSVParser parser = CSVParser.parse(text, format)) {
            return parser.stream().map(row -> row.stream().toList()).toList();
        }
    }

    private static Capture lead(String notes) {
        return capture(
                CaptureType.LEAD,
                new Contact("Jane", "Doe", "Northwind Labs", "CTO", "jane.doe@example.com", "+1 202 555 0143"),
                new Qualification(
                        Rating.HOT,
                        List.of(new Answer("BUYING_TIMELINE", "THIS_QUARTER"), new Answer("BUDGET", "APPROVED")),
                        notes),
                new Consent(true, "2027-01", Instant.parse("2027-01-20T10:30:20Z")));
    }

    private static Capture capture(CaptureType type, Contact contact, Qualification qualification, Consent consent) {
        return new Capture(
                UUID.randomUUID(),
                new Event(UUID.randomUUID(), "Roadshow Abidjan"),
                new Scanner(UUID.randomUUID(), "Awa"),
                type,
                CaptureSource.QR_VCARD,
                Instant.parse("2027-01-20T10:30:00Z"),
                contact,
                qualification,
                consent,
                CaptureStatus.RECEIVED);
    }
}
