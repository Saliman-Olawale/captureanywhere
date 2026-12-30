package com.captureanywhere.hub.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.within;

import com.captureanywhere.hub.IntegrationTest;
import com.captureanywhere.hub.TestData;
import com.captureanywhere.hub.domain.model.Capture;
import com.captureanywhere.hub.domain.model.CaptureStatus;
import com.captureanywhere.hub.domain.model.CaptureType;
import com.captureanywhere.hub.domain.model.CrmConnection;
import com.captureanywhere.hub.domain.model.CrmType;
import com.captureanywhere.hub.domain.model.DeliveryResult;
import com.captureanywhere.hub.domain.model.DeliveryResult.Delivered;
import com.captureanywhere.hub.domain.model.DeliveryResult.Rejected;
import com.captureanywhere.hub.domain.model.DeliveryResult.Retry;
import com.captureanywhere.hub.domain.model.ErrorReason;
import com.captureanywhere.hub.domain.model.Event;
import com.captureanywhere.hub.domain.model.FieldError;
import com.captureanywhere.hub.domain.model.FieldErrorCode;
import com.captureanywhere.hub.domain.model.Scanner;
import com.captureanywhere.hub.domain.model.SyncResult;
import com.captureanywhere.hub.domain.port.CaptureRepository;
import com.captureanywhere.hub.domain.port.CrmConnectionRepository;
import com.captureanywhere.hub.domain.port.CrmPort;
import com.captureanywhere.hub.domain.port.OutboxRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.simple.JdbcClient;

/** No transaction around the tests: the outbox is read and written in separate transactions, as in real life. */
@IntegrationTest
@ExtendWith(OutputCaptureExtension.class)
class DeliverCapturesTests {

    /** Plays the CRM: answers each capture with the given function, and remembers what it received. */
    private record FakeCrm(CrmType type, Function<Capture, DeliveryResult> answer, ConcurrentLinkedQueue<Capture> sent)
            implements CrmPort {

        FakeCrm(Function<Capture, DeliveryResult> answer) {
            this(CrmType.SALESFORCE, answer, new ConcurrentLinkedQueue<>());
        }

        @Override
        public List<DeliveryResult> deliver(CrmConnection connection, List<Capture> captures) {
            sent.addAll(captures);
            return captures.stream().map(answer).toList();
        }
    }

    @Autowired
    private OutboxRepository outbox;

    @Autowired
    private CrmConnectionRepository connections;

    @Autowired
    private CaptureRepository captures;

    @Autowired
    private ReceiveCaptures receiveCaptures;

    @Autowired
    private JdbcClient jdbc;

    private TestData data;
    private Event event;
    private Scanner scanner;

    @BeforeEach
    void createEvent() {
        jdbc.sql("DELETE FROM outbox").update();
        data = new TestData(jdbc);
        event = data.event(data.organisation(CrmType.SALESFORCE), "Roadshow Abidjan");
        scanner = data.scanner(event, "Awa");
    }

    @Test
    @DisplayName("TC-37-09 each of the 250 captures is IN_CRM with its own record id, and leaves the outbox")
    void savesEachResult() {
        List<UUID> ids = IntStream.range(0, 250).mapToObj(i -> waiting(0)).toList();

        assertThat(deliver(new FakeCrm(DeliverCapturesTests::accepted))).isEmpty();

        assertThat(captures.findResults(event, ids)).hasSize(250).allSatisfy(result -> {
            assertThat(result.status()).isEqualTo(CaptureStatus.IN_CRM);
            assertThat(result.deliveredAt()).isCloseTo(Instant.now(), within(1, ChronoUnit.MINUTES));
        });
        assertThat(jdbc.sql("SELECT count(*) FROM capture WHERE event_id = ? AND crm_record_id = 'r' || client_capture_id")
                .param(event.id()).query(Integer.class).single()).isEqualTo(250);
    }

    @Test
    @DisplayName("TC-37-10 a refused capture keeps the message of the CRM and the wrong field")
    void savesARefusal() {
        UUID good = waiting(0);
        UUID refused = waiting(0);
        List<FieldError> errors = List.of(new FieldError("contact.email", FieldErrorCode.REFUSED_BY_CRM));

        deliver(new FakeCrm(capture -> capture.clientCaptureId().equals(refused)
                ? new Rejected(refused, ErrorReason.INVALID_DATA, "INVALID_EMAIL_ADDRESS: a message", errors)
                : accepted(capture)));

        assertThat(result(good).status()).isEqualTo(CaptureStatus.IN_CRM);
        assertThat(result(refused)).isEqualTo(
                new SyncResult(refused, CaptureStatus.ERROR, null, ErrorReason.INVALID_DATA, errors));
        assertThat(column("error", refused)).isEqualTo("INVALID_EMAIL_ADDRESS: a message");
        assertThat(outbox.nextAttempt()).isEmpty();
    }

    @Test
    @DisplayName("TC-37-12 after a temporary problem the capture waits one minute, and nobody sends it before")
    void waitsBeforeTheNextAttempt() {
        UUID id = waiting(0);

        assertThat(deliver(new FakeCrm(DeliverCapturesTests::notNow))).hasValueSatisfying(next ->
                assertThat(next).isCloseTo(Instant.now().plusSeconds(60), within(5, ChronoUnit.SECONDS)));

        assertThat(result(id)).isEqualTo(SyncResult.received(id));
        assertThat(outboxColumn("attempts", id)).isEqualTo("1");
        assertThat(outboxColumn("last_error", id)).isEqualTo("a message");
        FakeCrm crm = new FakeCrm(DeliverCapturesTests::accepted);
        deliver(crm);
        assertThat(crm.sent()).isEmpty();
    }

    @Test
    @DisplayName("TC-37-16 at 23 h 59 min a failure still waits; at 24 h the capture is DELIVERY_EXPIRED")
    void stopsAfterADay() {
        UUID almost = waiting(25);
        UUID over = waiting(25);
        receivedAgo(almost, Duration.ofHours(24).minusMinutes(1));
        receivedAgo(over, Duration.ofHours(24));

        assertThat(deliver(new FakeCrm(DeliverCapturesTests::notNow))).hasValueSatisfying(next ->
                assertThat(next).isCloseTo(Instant.now().plusSeconds(60), within(5, ChronoUnit.SECONDS)));

        assertThat(result(almost).status()).isEqualTo(CaptureStatus.RECEIVED);
        assertThat(result(over)).isEqualTo(
                new SyncResult(over, CaptureStatus.ERROR, null, ErrorReason.DELIVERY_EXPIRED, List.of()));
    }

    @Test
    @DisplayName("TC-37-17 an expired capture sent again unchanged by the phone is delivered")
    void deliversAfterAResend() {
        UUID id = waiting(25);
        receivedAgo(id, Duration.ofHours(24));
        deliver(new FakeCrm(DeliverCapturesTests::notNow));
        Capture capture = captures.findByEvent(event, null).getFirst();

        receiveCaptures.receive(List.of(capture));
        deliver(new FakeCrm(DeliverCapturesTests::accepted));

        assertThat(result(id).status()).isEqualTo(CaptureStatus.IN_CRM);
    }

    @Test
    @DisplayName("TC-37-18 no alert after 4 failed attempts, an alert after 5, and the capture still waits")
    void alertsAfterFiveAttempts(CapturedOutput logs) {
        waiting(3);
        deliver(new FakeCrm(DeliverCapturesTests::notNow));
        assertThat(logs).doesNotContain("ALERT");

        UUID id = waiting(4);
        deliver(new FakeCrm(DeliverCapturesTests::notNow));

        assertThat(logs).contains("1 captures cannot be sent to SALESFORCE").doesNotContain("a message", "Jane");
        assertThat(outboxColumn("attempts", id)).isEqualTo("5");
    }

    @Test
    @DisplayName("TC-37-18 when the CRM refuses the hub, the alert comes at the first attempt")
    void alertsAtOnceWhenAccessIsRefused(CapturedOutput logs) {
        waiting(0);

        deliver(new FakeCrm(capture -> new Retry(capture.clientCaptureId(), "a message", true)));

        assertThat(logs).contains("ALERT");
    }

    @Test
    @DisplayName("TC-37-19 a CRM without an adapter does not block the others")
    void ignoresAMissingAdapter() {
        UUID delivered = waiting(0);
        Event hubspotEvent = data.event(data.organisation(CrmType.HUBSPOT), "Open day Lomé");
        UUID blocked = data.capture(
                hubspotEvent, data.scanner(hubspotEvent, "Kofi"), CaptureType.LEAD, CaptureStatus.RECEIVED);
        putInOutbox(blocked, 0);

        deliver(new FakeCrm(DeliverCapturesTests::accepted));

        assertThat(result(delivered).status()).isEqualTo(CaptureStatus.IN_CRM);
        assertThat(outboxColumn("last_error", blocked)).contains("No adapter for HUBSPOT");
    }

    @Test
    @DisplayName("TC-37-19 two adapters for the same CRM stop the hub")
    void refusesTwoAdapters() {
        assertThatIllegalStateException()
                .isThrownBy(() -> new CrmAdapterRegistry(List.of(
                        new FakeCrm(DeliverCapturesTests::accepted), new FakeCrm(DeliverCapturesTests::accepted))))
                .withMessage("Two adapters for SALESFORCE");
    }

    @Test
    @DisplayName("a capture edited while it is being sent is sent again, with its new content")
    void sendsAnEditMadeDuringTheDelivery() {
        UUID id = waiting(0);
        FakeCrm crm = new FakeCrm(capture -> {
            if (capture.capturedAt().equals(Instant.parse("2027-01-20T10:30:00Z"))) {
                receiveCaptures.receive(List.of(new Capture(id, capture.event(), capture.scanner(), capture.type(),
                        capture.source(), Instant.parse("2027-01-20T10:45:00Z"), capture.contact(),
                        capture.qualification(), capture.consent(), capture.status())));
            }
            return accepted(capture);
        });

        deliver(crm);

        assertThat(crm.sent()).extracting(Capture::capturedAt)
                .containsExactly(Instant.parse("2027-01-20T10:30:00Z"), Instant.parse("2027-01-20T10:45:00Z"));
        assertThat(result(id).status()).isEqualTo(CaptureStatus.IN_CRM);
    }

    @RepeatedTest(5)
    @DisplayName("TC-37-22 two deliveries at the same time never send the same capture")
    void sendsOnce() throws Exception {
        List<UUID> ids = IntStream.range(0, 50).mapToObj(i -> waiting(0)).toList();
        FakeCrm crm = new FakeCrm(DeliverCapturesTests::accepted);
        CyclicBarrier start = new CyclicBarrier(2);

        try (ExecutorService threads = Executors.newFixedThreadPool(2)) {
            List<Future<?>> runs = IntStream.range(0, 2).<Future<?>>mapToObj(i -> threads.submit(() -> {
                start.await();
                return deliver(crm);
            })).toList();
            for (Future<?> run : runs) {
                run.get();
            }
        }

        assertThat(crm.sent()).extracting(Capture::clientCaptureId).containsExactlyInAnyOrderElementsOf(ids);
    }

    private Optional<Instant> deliver(CrmPort crm) {
        return new DeliverCaptures(outbox, connections, new CrmAdapterRegistry(List.of(crm))).deliverDue();
    }

    private static DeliveryResult accepted(Capture capture) {
        return new Delivered(capture.clientCaptureId(), "r" + capture.clientCaptureId());
    }

    private static DeliveryResult notNow(Capture capture) {
        return new Retry(capture.clientCaptureId(), "a message", false);
    }

    private UUID waiting(int attempts) {
        UUID id = data.capture(event, scanner, CaptureType.LEAD, CaptureStatus.RECEIVED);
        receivedAgo(id, Duration.ZERO);
        putInOutbox(id, attempts);
        return id;
    }

    private void putInOutbox(UUID id, int attempts) {
        jdbc.sql("""
                        INSERT INTO outbox (id, capture_id, attempts, next_attempt_at)
                        SELECT gen_random_uuid(), id, ?, now() FROM capture WHERE client_capture_id = ?
                        """)
                .params(attempts, id)
                .update();
    }

    private void receivedAgo(UUID id, Duration age) {
        jdbc.sql("UPDATE capture SET received_at = ? WHERE client_capture_id = ?")
                .params(OffsetDateTime.now().minus(age), id)
                .update();
    }

    private SyncResult result(UUID id) {
        return captures.findResults(event, List.of(id)).getFirst();
    }

    private String column(String name, UUID id) {
        return jdbc.sql("SELECT " + name + " FROM capture WHERE client_capture_id = ?")
                .param(id).query(String.class).single();
    }

    private String outboxColumn(String name, UUID id) {
        return jdbc.sql("SELECT o." + name
                        + "::text FROM outbox o JOIN capture c ON c.id = o.capture_id WHERE c.client_capture_id = ?")
                .param(id).query(String.class).single();
    }
}
