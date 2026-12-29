package com.captureanywhere.hub.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CaptureTest {

    private static final Instant SCANNED_AT = Instant.parse("2027-01-20T10:30:00Z");

    @Test
    void refusesALeadWithoutAConsentChoice() {
        assertThatThrownBy(() -> capture(CaptureType.LEAD, null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void acceptsACheckInWithoutConsent() {
        assertThat(capture(CaptureType.CHECK_IN, null, null).consent()).isNull();
    }

    @Test
    void replacesAMissingQualificationWithAnEmptyOne() {
        assertThat(capture(CaptureType.CHECK_IN, null, null).qualification())
                .isEqualTo(Qualification.NONE);
    }

    @Test
    void neverPrintsPersonalData() {
        Qualification qualification =
                new Qualification(Rating.HOT, List.of(), "Call Jane on Monday");
        Consent consent = new Consent(true, "2027-01", SCANNED_AT);

        assertThat(capture(CaptureType.LEAD, qualification, consent).toString())
                .doesNotContain("Jane", "Doe", "jane.doe@example.com", "+1 202 555 0143");
    }

    private static Capture capture(CaptureType type, Qualification qualification, Consent consent) {
        return new Capture(
                UUID.randomUUID(),
                new Event(UUID.randomUUID(), "Roadshow Abidjan"),
                new Scanner(UUID.randomUUID(), "Awa"),
                type,
                CaptureSource.QR_VCARD,
                SCANNED_AT,
                new Contact("Jane", "Doe", null, null, "jane.doe@example.com", "+1 202 555 0143"),
                qualification,
                consent,
                CaptureStatus.RECEIVED);
    }
}
