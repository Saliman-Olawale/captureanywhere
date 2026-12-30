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
import com.captureanywhere.hub.domain.model.StoredCapture;
import com.captureanywhere.hub.domain.model.SyncResult;
import com.captureanywhere.hub.domain.port.CaptureRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

@Repository
class JdbcCaptureRepository implements CaptureRepository {

    private static final String SELECT = """
            SELECT c.client_capture_id, c.type, c.source, c.captured_at, c.contact, c.qualification,
                   c.consent_given, c.consent_text_version, c.consent_recorded_at, c.sync_status,
                   c.delivered_at, c.error_reason, c.error_details,
                   e.id AS event_id, e.name AS event_name, s.id AS scanner_id, s.display_name AS scanner_name
            FROM capture c
            JOIN event e ON e.id = c.event_id
            JOIN scanner_device s ON s.id = c.scanner_device_id
            """;

    private final JdbcClient jdbc;
    private final NamedParameterJdbcTemplate batch;
    private final JsonMapper json;

    JdbcCaptureRepository(JdbcClient jdbc, NamedParameterJdbcTemplate batch, JsonMapper json) {
        this.jdbc = jdbc;
        this.batch = batch;
        this.json = json;
    }

    @Override
    public List<Capture> findByEvent(Event event, CaptureStatus status) {
        return jdbc.sql(SELECT + """
                        WHERE c.event_id = :eventId
                          AND c.contact IS NOT NULL
                          AND c.sync_status = COALESCE(CAST(:status AS varchar), c.sync_status)
                        ORDER BY c.captured_at, c.client_capture_id
                        """)
                .param("eventId", event.id())
                .param("status", status == null ? null : status.name())
                .query((row, rowNumber) -> capture(row))
                .list();
    }

    @Override
    public List<SyncResult> findResults(Event event, Collection<UUID> clientCaptureIds) {
        return jdbc.sql("""
                        SELECT client_capture_id, sync_status, delivered_at, error_reason, error_details
                        FROM capture
                        WHERE event_id = :eventId AND client_capture_id IN (:ids)
                        """)
                .param("eventId", event.id())
                .param("ids", clientCaptureIds)
                .query((row, rowNumber) -> result(row))
                .list();
    }

    @Override
    public Set<UUID> saveNew(Collection<Capture> captures) {
        // One count per capture: 1 when it was inserted, 0 when its id already existed.
        int[] inserted = batch.batchUpdate("""
                INSERT INTO capture (id, client_capture_id, event_id, scanner_device_id, type, source,
                                     contact, qualification, consent_given, consent_text_version,
                                     consent_recorded_at, captured_at, received_at, sync_status)
                VALUES (gen_random_uuid(), :clientCaptureId, :eventId, :scannerId, :type, :source,
                        CAST(:contact AS jsonb), CAST(:qualification AS jsonb), :consentGiven, :consentTextVersion,
                        :consentRecordedAt, :capturedAt, now(), 'RECEIVED')
                ON CONFLICT (client_capture_id) DO NOTHING
                """, parameters(captures));
        Set<UUID> saved = new HashSet<>();
        int i = 0;
        for (Capture capture : captures) {
            if (inserted[i++] == 1) {
                saved.add(capture.clientCaptureId());
            }
        }
        putInOutbox(saved);
        return saved;
    }

    @Override
    public List<StoredCapture> findAndLock(Collection<UUID> clientCaptureIds) {
        if (clientCaptureIds.isEmpty()) {
            return List.of();
        }
        return jdbc.sql(SELECT + """
                        WHERE c.client_capture_id IN (:ids)
                        ORDER BY c.client_capture_id
                        FOR UPDATE OF c
                        """)
                .param("ids", clientCaptureIds)
                .query((row, rowNumber) -> new StoredCapture(capture(row), result(row)))
                .list();
    }

    @Override
    public void sendAgain(Collection<Capture> captures) {
        batch.batchUpdate("""
                UPDATE capture
                SET scanner_device_id = :scannerId, type = :type, source = :source,
                    contact = CAST(:contact AS jsonb), qualification = CAST(:qualification AS jsonb),
                    consent_given = :consentGiven, consent_text_version = :consentTextVersion,
                    consent_recorded_at = :consentRecordedAt, captured_at = :capturedAt, received_at = now(),
                    sync_status = 'RECEIVED', delivered_at = NULL,
                    error_reason = NULL, error = NULL, error_details = NULL
                WHERE client_capture_id = :clientCaptureId
                """, parameters(captures));
        putInOutbox(captures.stream().map(Capture::clientCaptureId).toList());
    }

    /** One row at most per capture: an edited capture that still waits is sent once, with its last content. */
    private void putInOutbox(Collection<UUID> clientCaptureIds) {
        if (clientCaptureIds.isEmpty()) {
            return;
        }
        jdbc.sql("""
                        INSERT INTO outbox (id, capture_id, next_attempt_at)
                        SELECT gen_random_uuid(), id, now() FROM capture WHERE client_capture_id IN (:ids)
                        ON CONFLICT (capture_id) DO UPDATE
                        SET attempts = 0, next_attempt_at = excluded.next_attempt_at, last_error = NULL
                        """)
                .param("ids", clientCaptureIds)
                .update();
    }

    private SqlParameterSource[] parameters(Collection<Capture> captures) {
        return captures.stream().map(this::parameters).toArray(SqlParameterSource[]::new);
    }

    private SqlParameterSource parameters(Capture capture) {
        Consent consent = capture.consent();
        return new MapSqlParameterSource()
                .addValue("clientCaptureId", capture.clientCaptureId())
                .addValue("eventId", capture.event().id())
                .addValue("scannerId", capture.scanner().id())
                .addValue("type", capture.type().name())
                .addValue("source", capture.source().name())
                .addValue("contact", json.writeValueAsString(capture.contact()))
                .addValue("qualification", json.writeValueAsString(capture.qualification()))
                .addValue("consentGiven", consent == null ? null : consent.given())
                .addValue("consentTextVersion", consent == null ? null : consent.textVersion())
                .addValue("consentRecordedAt", consent == null ? null : timestamp(consent.recordedAt()))
                .addValue("capturedAt", timestamp(capture.capturedAt()));
    }

    private static OffsetDateTime timestamp(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }

    private SyncResult result(ResultSet row) throws SQLException {
        String reason = row.getString("error_reason");
        FieldError[] errors = fromJson(row, "error_details", FieldError[].class);
        return new SyncResult(
                row.getObject("client_capture_id", UUID.class),
                CaptureStatus.valueOf(row.getString("sync_status")),
                instant(row, "delivered_at"),
                reason == null ? null : ErrorReason.valueOf(reason),
                errors == null ? List.of() : List.of(errors));
    }

    private Capture capture(ResultSet row) throws SQLException {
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

    private static Instant instant(ResultSet row, String column) throws SQLException {
        OffsetDateTime value = row.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }

    private <T> T fromJson(ResultSet row, String column, Class<T> type) throws SQLException {
        String value = row.getString(column);
        return value == null ? null : json.readValue(value, type);
    }
}
