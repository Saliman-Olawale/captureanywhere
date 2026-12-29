package com.captureanywhere.hub.adapters.in.rest;

import com.captureanywhere.hub.domain.model.Answer;
import com.captureanywhere.hub.domain.model.Capture;
import com.captureanywhere.hub.domain.model.Consent;
import com.captureanywhere.hub.domain.model.Contact;
import com.captureanywhere.hub.domain.model.Qualification;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/** Builds the export file: one row per capture, with the columns of the API contract (CA-40). */
final class CapturesCsv {

    /** Tells Excel that the file is in UTF-8. Without it, accents are wrong. */
    private static final String BYTE_ORDER_MARK = "\uFEFF";

    private static final List<String> HEADER = List.of(
            "clientCaptureId", "type", "status", "capturedAt", "eventName", "scannerName", "source",
            "firstName", "lastName", "company", "jobTitle", "email", "phone", "rating", "answers",
            "notes", "consentGiven", "consentTextVersion", "consentRecordedAt");

    /** Line break of RFC 4180. */
    private static final String END_OF_ROW = "\r\n";

    private CapturesCsv() {
    }

    static byte[] of(List<Capture> captures, CsvSeparator separator) {
        StringBuilder csv = new StringBuilder(BYTE_ORDER_MARK);
        csv.append(String.join(separator.character, HEADER)).append(END_OF_ROW);
        for (Capture capture : captures) {
            csv.append(String.join(separator.character, cells(capture))).append(END_OF_ROW);
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    /** Text typed by a person goes through CsvCell. Identifiers, dates and enum values are always safe. */
    private static List<String> cells(Capture capture) {
        Contact contact = capture.contact();
        Qualification qualification = capture.qualification();
        Consent consent = capture.consent(); // null for a check-in
        return List.of(
                capture.clientCaptureId().toString(),
                capture.type().name(),
                capture.status().name(),
                capture.capturedAt().toString(),
                CsvCell.text(capture.event().name()),
                CsvCell.text(capture.scanner().name()),
                capture.source().name(),
                CsvCell.text(contact.firstName()),
                CsvCell.text(contact.lastName()),
                CsvCell.text(contact.company()),
                CsvCell.text(contact.jobTitle()),
                CsvCell.text(contact.email()),
                CsvCell.phone(contact.phone()),
                Objects.toString(qualification.rating(), ""),
                CsvCell.text(answers(qualification.answers())),
                CsvCell.text(qualification.notes()),
                consent == null ? "" : String.valueOf(consent.given()),
                consent == null ? "" : CsvCell.text(consent.textVersion()),
                consent == null ? "" : consent.recordedAt().toString());
    }

    private static String answers(List<Answer> answers) {
        return answers.stream()
                .map(answer -> answer.question() + "=" + answer.answer())
                .collect(Collectors.joining("; "));
    }
}
