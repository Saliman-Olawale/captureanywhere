package com.captureanywhere.hub;

import com.captureanywhere.hub.domain.model.CaptureStatus;
import com.captureanywhere.hub.domain.model.CaptureType;
import com.captureanywhere.hub.domain.model.CrmType;
import com.captureanywhere.hub.domain.model.Event;
import com.captureanywhere.hub.domain.model.Scanner;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Writes fictitious rows for the integration tests. */
public class TestData {

    private static final String CONTACT = """
            {"firstName": "Jane", "lastName": "Doe", "email": "jane.doe@example.com", "phone": "+1 202 555 0143"}
            """;
    private static final String QUALIFICATION = """
            {"rating": "HOT", "answers": [{"question": "BUYING_TIMELINE", "answer": "THIS_QUARTER"}],
             "notes": "Wants a demo"}
            """;

    private final JdbcClient jdbc;

    public TestData(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public UUID organisation() {
        return organisation(CrmType.CSV);
    }

    public UUID organisation(CrmType crmType) {
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO organisation (id, name, crm_type) VALUES (?, 'Northwind Labs', ?)")
                .params(id, crmType.name())
                .update();
        return id;
    }

    /** Returns the key as the organisation received it. PostgreSQL computes the hash, not the code under test. */
    public String apiKey(UUID organisationId) {
        String key = "test-" + UUID.randomUUID();
        jdbc.sql("""
                        INSERT INTO api_key (id, organisation_id, prefix, key_hash, created_at)
                        VALUES (?, ?, 'test-', encode(sha256(convert_to(?, 'UTF8')), 'hex'), now())
                        """)
                .params(UUID.randomUUID(), organisationId, key)
                .update();
        return key;
    }

    public Event event(UUID organisationId, String name) {
        UUID id = UUID.randomUUID();
        jdbc.sql("""
                        INSERT INTO event (id, organisation_id, name, starts_on, ends_on, time_zone,
                                           invitation_hash, invitation_encrypted)
                        VALUES (?, ?, ?, '2027-01-20', '2027-01-21', 'Africa/Abidjan', ?, CAST('' AS bytea))
                        """)
                .params(id, organisationId, name, id.toString())
                .update();
        return new Event(id, name);
    }

    public Scanner scanner(Event event, String name) {
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO scanner_device (id, event_id, display_name, device_id) VALUES (?, ?, ?, ?)")
                .params(id, event.id(), name, UUID.randomUUID())
                .update();
        return new Scanner(id, name);
    }

    /** Returns the client capture id. */
    public UUID capture(Event event, Scanner scanner, CaptureType type, CaptureStatus status) {
        UUID clientCaptureId = UUID.randomUUID();
        boolean lead = type == CaptureType.LEAD;
        jdbc.sql("""
                        INSERT INTO capture (id, client_capture_id, event_id, scanner_device_id, type, source,
                                             contact, qualification, consent_given, consent_text_version,
                                             consent_recorded_at, captured_at, received_at, sync_status, error_reason)
                        VALUES (?, ?, ?, ?, ?, 'QR_VCARD', CAST(? AS jsonb), CAST(? AS jsonb), ?, ?,
                                CAST(? AS timestamptz), '2027-01-20T10:30:00Z', '2027-01-20T10:31:00Z', ?, ?)
                        """)
                .params(UUID.randomUUID(), clientCaptureId, event.id(), scanner.id(), type.name(),
                        CONTACT, lead ? QUALIFICATION : null, lead ? true : null, lead ? "2027-01" : null,
                        lead ? "2027-01-20T10:30:20Z" : null, status.name(),
                        status == CaptureStatus.ERROR ? "INVALID_DATA" : null)
                .update();
        return clientCaptureId;
    }
}
