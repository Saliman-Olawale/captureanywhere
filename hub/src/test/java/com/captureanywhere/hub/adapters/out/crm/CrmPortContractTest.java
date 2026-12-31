package com.captureanywhere.hub.adapters.out.crm;

import static org.assertj.core.api.Assertions.assertThat;

import com.captureanywhere.hub.domain.model.Capture;
import com.captureanywhere.hub.domain.model.CaptureSource;
import com.captureanywhere.hub.domain.model.CaptureStatus;
import com.captureanywhere.hub.domain.model.CaptureType;
import com.captureanywhere.hub.domain.model.Contact;
import com.captureanywhere.hub.domain.model.CrmConnection;
import com.captureanywhere.hub.domain.model.DeliveryResult;
import com.captureanywhere.hub.domain.model.DeliveryResult.Delivered;
import com.captureanywhere.hub.domain.model.DeliveryResult.Rejected;
import com.captureanywhere.hub.domain.model.DeliveryResult.Retry;
import com.captureanywhere.hub.domain.model.Event;
import com.captureanywhere.hub.domain.model.Scanner;
import com.captureanywhere.hub.domain.port.CrmPort;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The same promises for every CRM that receives captures (ADR-014). A new adapter extends this class and plays its
 * own CRM, which refuses {@link #REFUSED_EMAIL} and gives back the same record for the same capture.
 */
public abstract class CrmPortContractTest {

    protected static final String REFUSED_EMAIL = "refused@example.com";

    protected abstract CrmPort adapter();

    protected abstract CrmConnection connection();

    protected abstract void stopTheCrm();

    @Test
    @DisplayName("contract: exactly one result per capture, whatever their number")
    void answersForEachCapture() {
        List<Capture> captures = Stream.generate(() -> capture(UUID.randomUUID(), "ama@example.com")).limit(450).toList();

        List<DeliveryResult> results = adapter().deliver(connection(), captures);

        assertThat(results).allMatch(Delivered.class::isInstance)
                .extracting(DeliveryResult::clientCaptureId)
                .containsExactlyInAnyOrderElementsOf(captures.stream().map(Capture::clientCaptureId).toList());
    }

    @Test
    @DisplayName("contract: a refused capture does not block the others")
    void isolatesAnError() {
        Capture refused = capture(UUID.randomUUID(), REFUSED_EMAIL);
        Capture good = capture(UUID.randomUUID(), "ama@example.com");

        assertThat(adapter().deliver(connection(), List.of(refused, good))).satisfiesExactlyInAnyOrder(
                result -> assertThat(result).isInstanceOf(Rejected.class)
                        .extracting(DeliveryResult::clientCaptureId).isEqualTo(refused.clientCaptureId()),
                result -> assertThat(result).isInstanceOf(Delivered.class)
                        .extracting(DeliveryResult::clientCaptureId).isEqualTo(good.clientCaptureId()));
    }

    @Test
    @DisplayName("contract: a capture sent again, even edited, keeps its record")
    void createsNoDuplicate() {
        UUID id = UUID.randomUUID();
        List<DeliveryResult> first = adapter().deliver(connection(), List.of(capture(id, "ama@example.com")));
        List<DeliveryResult> again = adapter().deliver(connection(), List.of(capture(id, "ama.owusu@example.com")));

        assertThat(first).singleElement().isInstanceOf(Delivered.class).isEqualTo(again.getFirst());
    }

    @Test
    @DisplayName("contract: when the CRM is down, every capture waits and nothing is thrown")
    void waitsWhenTheCrmIsDown() {
        stopTheCrm();
        List<Capture> captures = List.of(
                capture(UUID.randomUUID(), "ama@example.com"), capture(UUID.randomUUID(), "ama@example.com"));

        assertThat(adapter().deliver(connection(), captures)).hasSize(2)
                .allMatch(result -> result instanceof Retry retry && !retry.accessRefused());
    }

    private static Capture capture(UUID id, String email) {
        return new Capture(id, new Event(UUID.randomUUID(), "Open day Lomé"), new Scanner(UUID.randomUUID(), "Kofi"),
                CaptureType.CHECK_IN, CaptureSource.MANUAL, Instant.parse("2027-01-20T08:05:00Z"),
                new Contact("Ama", "Owusu", null, null, email, null), null, null, CaptureStatus.RECEIVED);
    }
}
