package com.captureanywhere.hub.adapters.out.persistence;

import com.captureanywhere.hub.domain.model.CaptureStatus;
import com.captureanywhere.hub.domain.model.CrmType;
import com.captureanywhere.hub.domain.model.DeliveryOutcome;
import com.captureanywhere.hub.domain.model.DeliveryOutcome.Closed;
import com.captureanywhere.hub.domain.model.DeliveryOutcome.Postponed;
import com.captureanywhere.hub.domain.model.TakenCaptures;
import com.captureanywhere.hub.domain.model.TakenCaptures.Waiting;
import com.captureanywhere.hub.domain.port.OutboxRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Repository
class JdbcOutboxRepository implements OutboxRepository {

    private record Row(UUID organisationId, CrmType crmType, Instant takenUntil, Waiting waiting) {
    }

    private final JdbcClient jdbc;
    private final NamedParameterJdbcTemplate batch;
    private final JsonMapper json;
    private final CaptureRows rows;

    JdbcOutboxRepository(JdbcClient jdbc, NamedParameterJdbcTemplate batch, JsonMapper json, CaptureRows rows) {
        this.jdbc = jdbc;
        this.batch = batch;
        this.json = json;
        this.rows = rows;
    }

    /**
     * SKIP LOCKED leaves the rows that another call is taking. Ten minutes are more than enough to send 1000 captures,
     * even when the CRM is slow.
     */
    @Override
    public Optional<TakenCaptures> takeDue() {
        List<Row> taken = jdbc.sql("""
                        WITH due AS (
                            SELECT o.id
                            FROM outbox o
                            JOIN capture c ON c.id = o.capture_id
                            JOIN event e ON e.id = c.event_id
                            WHERE o.next_attempt_at <= now()
                              AND e.organisation_id = (
                                  SELECT first_event.organisation_id
                                  FROM outbox first
                                  JOIN capture first_capture ON first_capture.id = first.capture_id
                                  JOIN event first_event ON first_event.id = first_capture.event_id
                                  WHERE first.next_attempt_at <= now()
                                  ORDER BY first.next_attempt_at
                                  LIMIT 1)
                            ORDER BY o.next_attempt_at
                            LIMIT 1000
                            FOR UPDATE OF o SKIP LOCKED
                        )
                        UPDATE outbox o
                        SET next_attempt_at = now() + interval '10 minutes'
                        FROM due, capture c
                        JOIN event e ON e.id = c.event_id
                        JOIN organisation g ON g.id = e.organisation_id
                        JOIN scanner_device s ON s.id = c.scanner_device_id
                        WHERE o.id = due.id AND c.id = o.capture_id
                        RETURNING g.id AS organisation_id, g.crm_type, o.next_attempt_at, o.attempts, c.received_at,
                        """ + CaptureRows.COLUMNS)
                .query((row, rowNumber) -> row(row))
                .list();
        return taken.stream().findFirst().map(first -> new TakenCaptures(
                first.organisationId(), first.crmType(), first.takenUntil(),
                taken.stream().map(Row::waiting).toList()));
    }

    /**
     * An edit puts the capture back in the outbox with another time: comparing the time finds the captures that did not
     * change. The captures are locked first, in the same order as when they are received, to avoid a deadlock.
     */
    @Override
    @Transactional
    public void save(TakenCaptures taken, List<DeliveryOutcome> outcomes) {
        jdbc.sql("""
                        SELECT id FROM capture WHERE client_capture_id IN (:ids)
                        ORDER BY client_capture_id
                        FOR UPDATE
                        """)
                .param("ids", outcomes.stream().map(DeliveryOutcome::clientCaptureId).toList())
                .query(UUID.class)
                .list();
        batch.batchUpdate("""
                WITH sent AS (
                    DELETE FROM outbox o USING capture c
                    WHERE c.id = o.capture_id AND c.client_capture_id = :id AND o.next_attempt_at = :takenUntil
                    RETURNING o.capture_id
                )
                UPDATE capture c
                SET sync_status = :status, delivered_at = :deliveredAt,
                    crm_record_id = COALESCE(:crmRecordId, c.crm_record_id),
                    error_reason = :reason, error = :message, error_details = CAST(:errors AS jsonb)
                FROM sent
                WHERE c.id = sent.capture_id
                """, parameters(outcomes, Closed.class, taken));
        batch.batchUpdate("""
                UPDATE outbox o
                SET attempts = o.attempts + 1, next_attempt_at = :nextAttempt, last_error = :message
                FROM capture c
                WHERE c.id = o.capture_id AND c.client_capture_id = :id AND o.next_attempt_at = :takenUntil
                """, parameters(outcomes, Postponed.class, taken));
    }

    @Override
    public Optional<Instant> nextAttempt() {
        return jdbc.sql("SELECT min(next_attempt_at) AS next_attempt_at FROM outbox")
                .query((row, rowNumber) -> Optional.ofNullable(CaptureRows.instant(row, "next_attempt_at")))
                .single();
    }

    private Row row(ResultSet row) throws SQLException {
        return new Row(
                row.getObject("organisation_id", UUID.class),
                CrmType.valueOf(row.getString("crm_type")),
                CaptureRows.instant(row, "next_attempt_at"),
                new Waiting(rows.capture(row), row.getInt("attempts"), CaptureRows.instant(row, "received_at")));
    }

    private SqlParameterSource[] parameters(
            List<DeliveryOutcome> outcomes, Class<? extends DeliveryOutcome> type, TakenCaptures taken) {
        OffsetDateTime takenUntil = timestamp(taken.takenUntil());
        return outcomes.stream()
                .filter(type::isInstance)
                .map(outcome -> parameters(outcome).addValue("takenUntil", takenUntil))
                .toArray(SqlParameterSource[]::new);
    }

    private MapSqlParameterSource parameters(DeliveryOutcome outcome) {
        MapSqlParameterSource parameters = new MapSqlParameterSource("id", outcome.clientCaptureId());
        return switch (outcome) {
            case Closed closed -> parameters
                    .addValue("status", closed.status().name())
                    .addValue("deliveredAt",
                            closed.status() == CaptureStatus.ERROR ? null : timestamp(Instant.now()))
                    .addValue("crmRecordId", closed.crmRecordId())
                    .addValue("reason", closed.reason() == null ? null : closed.reason().name())
                    .addValue("message", closed.crmMessage())
                    .addValue("errors", closed.errors().isEmpty() ? null : json.writeValueAsString(closed.errors()));
            case Postponed postponed -> parameters
                    .addValue("nextAttempt", timestamp(postponed.nextAttempt()))
                    .addValue("message", postponed.crmMessage());
        };
    }

    private static OffsetDateTime timestamp(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
