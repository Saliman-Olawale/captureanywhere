package com.captureanywhere.hub.adapters.out.persistence;

import com.captureanywhere.hub.domain.model.Capture;
import com.captureanywhere.hub.domain.model.CaptureSource;
import com.captureanywhere.hub.domain.model.CaptureStatus;
import com.captureanywhere.hub.domain.model.CaptureType;
import com.captureanywhere.hub.domain.model.Consent;
import com.captureanywhere.hub.domain.model.Contact;
import com.captureanywhere.hub.domain.model.ErrorReason;
import com.captureanywhere.hub.domain.model.Event;
import com.captureanywhere.hub.domain.model.FieldError;
import com.captureanywhere.hub.domain.model.Qualification;
import com.captureanywhere.hub.domain.model.Scanner;
import com.captureanywhere.hub.domain.model.SyncResult;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Turns a row into a Capture, for the captures and for the outbox. */
@Component
class CaptureRows {

    /** c is the table capture, e the event and s the scanner_device. */
    static final String COLUMNS = """
            c.client_capture_id, c.type, c.source, c.captured_at, c.contact, c.qualification,
            c.consent_given, c.consent_text_version, c.consent_recorded_at, c.sync_status,
            c.delivered_at, c.error_reason, c.error_details,
            e.id AS event_id, e.name AS event_name, s.id AS scanner_id, s.display_name AS scanner_name""";

    private final JsonMapper json;

    CaptureRows(JsonMapper json) {
        this.json = json;
    }

    SyncResult result(ResultSet row) throws SQLException {
        String reason = row.getString("error_reason");
        FieldError[] errors = fromJson(row, "error_details", FieldError[].class);
        return new SyncResult(
                row.getObject("client_capture_id", UUID.class),
                CaptureStatus.valueOf(row.getString("sync_status")),
                instant(row, "delivered_at"),
                reason == null ? null : ErrorReason.valueOf(reason),
                errors == null ? List.of() : List.of(errors));
    }

    Capture capture(ResultSet row) throws SQLException {
        return new Capture(
                row.getObject("client_capture_id", UUID.class),
                new Event(row.getObject("event_id", UUID.class), row.getString("event_name")),
                new Scanner(row.getObject("scanner_id", UUID.class), row.getString("scanner_name")),
                CaptureType.valueOf(row.getString("type")),
                CaptureSource.valueOf(row.getString("source")),
                instant(row, "captured_at"),
                fromJson(row, "contact", Contact.class),
                fromJson(row, "qualification", Qualification.class),
                consent(row),
                CaptureStatus.valueOf(row.getString("sync_status")));
    }

    /** A check-in has no consent choice: its three columns are empty. */
    private static Consent consent(ResultSet row) throws SQLException {
        String textVersion = row.getString("consent_text_version");
        return textVersion == null
                ? null
                : new Consent(row.getBoolean("consent_given"), textVersion, instant(row, "consent_recorded_at"));
    }

    static Instant instant(ResultSet row, String column) throws SQLException {
        OffsetDateTime value = row.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }

    private <T> T fromJson(ResultSet row, String column, Class<T> type) throws SQLException {
        String value = row.getString(column);
        return value == null ? null : json.readValue(value, type);
    }
}
