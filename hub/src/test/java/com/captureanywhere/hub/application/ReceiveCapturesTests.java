package com.captureanywhere.hub.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.captureanywhere.hub.IntegrationTest;
import com.captureanywhere.hub.TestData;
import com.captureanywhere.hub.domain.model.Answer;
import com.captureanywhere.hub.domain.model.Capture;
import com.captureanywhere.hub.domain.model.CaptureSource;
import com.captureanywhere.hub.domain.model.CaptureStatus;
import com.captureanywhere.hub.domain.model.CaptureType;
import com.captureanywhere.hub.domain.model.Consent;
import com.captureanywhere.hub.domain.model.Contact;
import com.captureanywhere.hub.domain.model.ErrorReason;
import com.captureanywhere.hub.domain.model.Event;
import com.captureanywhere.hub.domain.model.FieldError;
import com.captureanywhere.hub.domain.model.FieldErrorCode;
import com.captureanywhere.hub.domain.model.Qualification;
import com.captureanywhere.hub.domain.model.Rating;
import com.captureanywhere.hub.domain.model.Scanner;
import com.captureanywhere.hub.domain.model.SyncResult;
import com.captureanywhere.hub.domain.port.CaptureRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;

/** No transaction around the tests: each call of the use case has its own, as in real life. */
@IntegrationTest
class ReceiveCapturesTests {

    @Autowired
    private ReceiveCaptures receiveCaptures;

    @Autowired
    private CaptureRepository captures;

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
    @DisplayName("TC-31-01 a new capture is saved with one outbox row")
    void savesANewCapture() {
        Capture capture = lead("+1 202 555 0143");

        assertThat(receiveCaptures.receive(List.of(capture))).containsExactly(received(capture));
        assertThat(captures.findByEvent(event, null)).containsExactly(capture);
        assertThat(outboxRows(capture)).isEqualTo(1);
    }

    @Test
    @DisplayName("TC-31-02 the same batch sent again gives the same answer and changes nothing")
    void recognisesAResend() {
        Capture capture = lead("+1 202 555 0143");
        List<SyncResult> firstAnswer = receiveCaptures.receive(List.of(capture));
        jdbc.sql("UPDATE outbox SET attempts = 3 WHERE capture_id = " + captureId(capture)).update();

        assertThat(receiveCaptures.receive(List.of(capture))).isEqualTo(firstAnswer);
        assertThat(captures.findByEvent(event, null)).hasSize(1);
        assertThat(attempts(capture)).isEqualTo(3);
    }

    @Test
    @DisplayName("TC-31-04 a capture edited before its delivery is sent once, with its last content")
    void replacesAnEditedCapture() {
        Capture capture = lead("+1 202 555 0143");
        Capture edited = withPhone(capture, "+1 202 555 0199");
        receiveCaptures.receive(List.of(capture));

        assertThat(receiveCaptures.receive(List.of(edited))).containsExactly(received(capture));
        assertThat(captures.findByEvent(event, null)).containsExactly(edited);
        assertThat(outboxRows(capture)).isEqualTo(1);
    }

    @Test
    @DisplayName("a delivered capture: same content keeps IN_CRM, new content is sent again to the same CRM record")
    void handlesADeliveredCapture() {
        Capture capture = lead("+1 202 555 0143");
        receiveCaptures.receive(List.of(capture));
        finish(capture, "sync_status = 'IN_CRM', delivered_at = '2027-01-20T10:31:04Z', crm_record_id = 'a01'");

        assertThat(receiveCaptures.receive(List.of(capture))).containsExactly(new SyncResult(
                capture.clientCaptureId(), CaptureStatus.IN_CRM, Instant.parse("2027-01-20T10:31:04Z"), null,
                List.of()));
        assertThat(outboxRows(capture)).isZero();

        Capture edited = withPhone(capture, "+1 202 555 0199");
        assertThat(receiveCaptures.receive(List.of(edited))).containsExactly(received(capture));
        assertThat(outboxRows(capture)).isEqualTo(1);
        assertThat(jdbc.sql("SELECT crm_record_id FROM capture WHERE id = " + captureId(capture))
                .query(String.class).single()).isEqualTo("a01");
    }

    @Test
    @DisplayName("TC-31-08 a refused capture sent without a change is refused again, and sent again once corrected")
    void keepsARefusalUntilTheCorrection() {
        Capture capture = lead("+1 202 555 0143");
        receiveCaptures.receive(List.of(capture));
        finish(capture, """
                sync_status = 'ERROR', error_reason = 'INVALID_DATA', error = 'Invalid email',
                error_details = '[{"field": "contact.email", "code": "REFUSED_BY_CRM"}]'""");

        assertThat(receiveCaptures.receive(List.of(capture))).containsExactly(SyncResult.invalid(
                capture.clientCaptureId(), List.of(new FieldError("contact.email", FieldErrorCode.REFUSED_BY_CRM))));
        assertThat(outboxRows(capture)).isZero();

        assertThat(receiveCaptures.receive(List.of(withPhone(capture, null)))).containsExactly(received(capture));
        assertThat(outboxRows(capture)).isEqualTo(1);
    }

    @Test
    @DisplayName("a capture that expired is sent again even without a change (ADR-015)")
    void sendsAnExpiredCaptureAgain() {
        Capture capture = lead("+1 202 555 0143");
        receiveCaptures.receive(List.of(capture));
        finish(capture, "sync_status = 'ERROR', error_reason = 'DELIVERY_EXPIRED'");

        assertThat(receiveCaptures.receive(List.of(capture))).containsExactly(received(capture));
        assertThat(outboxRows(capture)).isEqualTo(1);
    }

    @Test
    @DisplayName("TC-31-09 a known and a new capture in the same batch")
    void handlesAMixedBatch() {
        Capture known = lead("+1 202 555 0143");
        Capture unknown = lead("+1 202 555 0144");
        receiveCaptures.receive(List.of(known));
        finish(known, "sync_status = 'READY_TO_EXPORT', delivered_at = now()");

        assertThat(receiveCaptures.receive(List.of(unknown, known))).extracting(SyncResult::status)
                .containsExactly(CaptureStatus.RECEIVED, CaptureStatus.READY_TO_EXPORT);
        assertThat(captures.findByEvent(event, null)).hasSize(2);
    }

    @Test
    @DisplayName("TC-31-10 the same id twice: refused with two contents, saved once with the same content")
    void handlesAnIdSentTwice() {
        Capture ambiguous = lead("+1 202 555 0143");
        Capture repeated = lead("+1 202 555 0144");

        List<SyncResult> results = receiveCaptures.receive(
                List.of(ambiguous, repeated, withPhone(ambiguous, "+1 202 555 0199"), repeated));

        SyncResult refused = refused(ambiguous, FieldErrorCode.DUPLICATE_IN_BATCH);
        assertThat(results).containsExactly(refused, received(repeated), refused, received(repeated));
        assertThat(captures.findByEvent(event, null)).containsExactly(repeated);
    }

    @Test
    @DisplayName("TC-31-12 the id of another event is refused and its capture does not change")
    void neverTouchesAnotherEvent() {
        Capture capture = lead("+1 202 555 0143");
        receiveCaptures.receive(List.of(capture));
        Event otherEvent = data.event(data.organisation(), "Open day Lomé");
        Capture stolen = new Capture(capture.clientCaptureId(), otherEvent, data.scanner(otherEvent, "Kofi"),
                capture.type(), capture.source(), capture.capturedAt(), withPhone(capture, null).contact(),
                capture.qualification(), capture.consent(), capture.status());

        assertThat(receiveCaptures.receive(List.of(stolen)))
                .containsExactly(refused(capture, FieldErrorCode.ID_NOT_AVAILABLE));
        assertThat(captures.findByEvent(event, null)).containsExactly(capture);
        assertThat(captures.findByEvent(otherEvent, null)).isEmpty();
    }

    @Test
    @DisplayName("TC-31-17 without its outbox row, the capture is not saved either")
    void savesEverythingOrNothing() {
        Capture capture = lead("+1 202 555 0143");
        jdbc.sql("ALTER TABLE outbox RENAME TO outbox_broken").update();
        try {
            assertThatThrownBy(() -> receiveCaptures.receive(List.of(capture)))
                    .isInstanceOf(DataAccessException.class);
        } finally {
            jdbc.sql("ALTER TABLE outbox_broken RENAME TO outbox").update();
        }
        assertThat(captures.findByEvent(event, null)).isEmpty();

        assertThat(receiveCaptures.receive(List.of(capture))).containsExactly(received(capture));
    }

    @RepeatedTest(value = 5, name = "TC-31-11 two identical requests at the same time ({currentRepetition}/5)")
    void handlesIdenticalRequestsAtTheSameTime() throws Exception {
        List<Capture> batch = IntStream.range(0, 50).mapToObj(i -> lead("+1 202 555 0143")).toList();
        CyclicBarrier start = new CyclicBarrier(2);
        Callable<List<SyncResult>> request = () -> {
            start.await();
            return receiveCaptures.receive(batch);
        };

        try (ExecutorService phones = Executors.newFixedThreadPool(2)) {
            List<SyncResult> expected = batch.stream().map(ReceiveCapturesTests::received).toList();
            for (Future<List<SyncResult>> answer : phones.invokeAll(List.of(request, request))) {
                assertThat(answer.get()).isEqualTo(expected);
            }
        }
        assertThat(captures.findByEvent(event, null)).hasSize(50);
        assertThat(jdbc.sql("SELECT count(*) FROM outbox o JOIN capture c ON c.id = o.capture_id WHERE c.event_id = ?")
                .param(event.id()).query(Integer.class).single()).isEqualTo(50);
    }

    /** What CA-37 will do after a delivery: store the result and empty the outbox. */
    private void finish(Capture capture, String result) {
        jdbc.sql("UPDATE capture SET " + result + " WHERE id = " + captureId(capture)).update();
        jdbc.sql("DELETE FROM outbox WHERE capture_id = " + captureId(capture)).update();
    }

    private static String captureId(Capture capture) {
        return "(SELECT id FROM capture WHERE client_capture_id = '" + capture.clientCaptureId() + "')";
    }

    private int outboxRows(Capture capture) {
        return jdbc.sql("SELECT count(*) FROM outbox WHERE capture_id = " + captureId(capture))
                .query(Integer.class).single();
    }

    private int attempts(Capture capture) {
        return jdbc.sql("SELECT attempts FROM outbox WHERE capture_id = " + captureId(capture))
                .query(Integer.class).single();
    }

    private static SyncResult received(Capture capture) {
        return SyncResult.received(capture.clientCaptureId());
    }

    private static SyncResult refused(Capture capture, FieldErrorCode code) {
        return SyncResult.invalid(capture.clientCaptureId(), List.of(new FieldError("clientCaptureId", code)));
    }

    private Capture lead(String phone) {
        return new Capture(
                UUID.randomUUID(),
                event,
                scanner,
                CaptureType.LEAD,
                CaptureSource.QR_VCARD,
                Instant.parse("2027-01-20T10:30:00Z"),
                new Contact("Jane", "Doe", null, "CTO", "jane.doe@example.com", phone),
                new Qualification(Rating.HOT, List.of(new Answer("BUYING_TIMELINE", "LATER")), "Kouassi Aké, 北京"),
                new Consent(true, "2027-01", Instant.parse("2027-01-20T10:30:20.123Z")),
                CaptureStatus.RECEIVED);
    }

    private static Capture withPhone(Capture capture, String phone) {
        Contact contact = capture.contact();
        return new Capture(capture.clientCaptureId(), capture.event(), capture.scanner(), capture.type(),
                capture.source(), capture.capturedAt(),
                new Contact(contact.firstName(), contact.lastName(), contact.company(), contact.jobTitle(),
                        contact.email(), phone),
                capture.qualification(), capture.consent(), capture.status());
    }
}
