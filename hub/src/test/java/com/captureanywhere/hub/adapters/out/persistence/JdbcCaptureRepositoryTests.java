package com.captureanywhere.hub.adapters.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.captureanywhere.hub.IntegrationTest;
import com.captureanywhere.hub.TestData;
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
import com.captureanywhere.hub.domain.port.CaptureRepository;
import com.captureanywhere.hub.domain.port.EventRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class JdbcCaptureRepositoryTests {

    @Autowired
    private EventRepository events;

    @Autowired
    private CaptureRepository captures;

    @Autowired
    private JdbcClient jdbc;

    private TestData data;
    private UUID organisationId;
    private Event event;
    private Scanner scanner;

    @BeforeEach
    void createEvent() {
        data = new TestData(jdbc);
        organisationId = data.organisation();
        event = data.event(organisationId, "Roadshow Abidjan");
        scanner = data.scanner(event, "Awa");
    }

    @Test
    @DisplayName("every field of a lead is read back")
    void readsEveryField() {
        UUID id = data.capture(event, scanner, CaptureType.LEAD, CaptureStatus.RECEIVED);

        assertThat(captures.findByEvent(event, null)).containsExactly(new Capture(
                id,
                event,
                scanner,
                CaptureType.LEAD,
                CaptureSource.QR_VCARD,
                Instant.parse("2027-01-20T10:30:00Z"),
                new Contact("Jane", "Doe", null, null, "jane.doe@example.com", "+1 202 555 0143"),
                new Qualification(Rating.HOT, List.of(new Answer("BUYING_TIMELINE", "THIS_QUARTER")), "Wants a demo"),
                new Consent(true, "2027-01", Instant.parse("2027-01-20T10:30:20Z")),
                CaptureStatus.RECEIVED));
    }

    @Test
    @DisplayName("TC-40-14 a check-in is read too, without a consent choice")
    void readsCheckIn() {
        data.capture(event, scanner, CaptureType.CHECK_IN, CaptureStatus.RECEIVED);

        Capture checkIn = captures.findByEvent(event, null).getFirst();

        assertThat(checkIn.type()).isEqualTo(CaptureType.CHECK_IN);
        assertThat(checkIn.consent()).isNull();
        assertThat(checkIn.qualification()).isEqualTo(Qualification.NONE);
    }

    @Test
    @DisplayName("TC-40-13 an organisation never sees the event of another one")
    void isolatesOrganisations() {
        Event otherEvent = data.event(data.organisation(), "Open day Lomé");
        data.capture(otherEvent, data.scanner(otherEvent, "Kofi"), CaptureType.LEAD, CaptureStatus.RECEIVED);
        UUID id = data.capture(event, scanner, CaptureType.LEAD, CaptureStatus.RECEIVED);

        assertThat(events.find(event.id(), organisationId)).contains(event);
        assertThat(events.find(otherEvent.id(), organisationId)).isEmpty();
        assertThat(captures.findByEvent(event, null)).extracting(Capture::clientCaptureId).containsExactly(id);
    }

    @Test
    @DisplayName("the status keeps only the matching captures")
    void filtersByStatus() {
        data.capture(event, scanner, CaptureType.LEAD, CaptureStatus.IN_CRM);
        UUID refused = data.capture(event, scanner, CaptureType.LEAD, CaptureStatus.ERROR);

        assertThat(captures.findByEvent(event, CaptureStatus.ERROR))
                .extracting(Capture::clientCaptureId)
                .containsExactly(refused);
    }

    @Test
    @DisplayName("a capture whose contact details were deleted is left out")
    void leavesOutDeletedContacts() {
        UUID id = data.capture(event, scanner, CaptureType.LEAD, CaptureStatus.IN_CRM);
        jdbc.sql("UPDATE capture SET contact = NULL WHERE client_capture_id = ?").param(id).update();

        assertThat(captures.findByEvent(event, null)).isEmpty();
    }
}
