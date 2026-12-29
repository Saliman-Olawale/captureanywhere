package com.captureanywhere.hub.adapters.out.persistence;

import com.captureanywhere.hub.domain.model.Capture;
import com.captureanywhere.hub.domain.model.CaptureSource;
import com.captureanywhere.hub.domain.model.CaptureStatus;
import com.captureanywhere.hub.domain.model.CaptureType;
import com.captureanywhere.hub.domain.model.Consent;
import com.captureanywhere.hub.domain.model.Contact;
import com.captureanywhere.hub.domain.model.Event;
import com.captureanywhere.hub.domain.model.Qualification;
import com.captureanywhere.hub.domain.model.Scanner;
import com.captureanywhere.hub.domain.port.CaptureRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

@Repository
class JdbcCaptureRepository implements CaptureRepository {

    private final JdbcClient jdbc;
    private final JsonMapper json;

    JdbcCaptureRepository(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    public List<Capture> findByEvent(Event event, CaptureStatus status) {
        return jdbc.sql("""
                        SELECT c.client_capture_id, c.type, c.source, c.captured_at, c.contact, c.qualification,
                               c.consent_given, c.consent_text_version, c.consent_recorded_at, c.sync_status,
                               s.id AS scanner_id, s.display_name AS scanner_name
                        FROM capture c
                        JOIN scanner_device s ON s.id = c.scanner_device_id
                        WHERE c.event_id = :eventId
                          AND c.contact IS NOT NULL
                          AND c.sync_status = COALESCE(CAST(:status AS varchar), c.sync_status)
                        ORDER BY c.captured_at, c.client_capture_id
                        """)
                .param("eventId", event.id())
                .param("status", status == null ? null : status.name())
                .query((row, rowNumber) -> capture(row, event))
                .list();
    }

    private Capture capture(ResultSet row, Event event) throws SQLException {
        return new Capture(
                row.getObject("client_capture_id", UUID.class),
                event,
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

    private static Instant instant(ResultSet row, String column) throws SQLException {
        return row.getObject(column, OffsetDateTime.class).toInstant();
    }

    private <T> T fromJson(ResultSet row, String column, Class<T> type) throws SQLException {
        String value = row.getString(column);
        return value == null ? null : json.readValue(value, type);
    }
}
