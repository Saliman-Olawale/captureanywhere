package com.captureanywhere.hub.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** One scan. The model is the same for every CRM (ADR-009). */
public record Capture(
        UUID clientCaptureId,
        Event event,
        Scanner scanner,
        CaptureType type,
        CaptureSource source,
        Instant capturedAt,
        Contact contact,
        Qualification qualification,
        Consent consent,
        CaptureStatus status) {

    public Capture {
        if (type == CaptureType.LEAD && consent == null) {
            throw new IllegalArgumentException("A lead needs a consent choice");
        }
        if (qualification == null) {
            qualification = Qualification.NONE;
        }
    }

    /**
     * The scanner and the status do not count: a phone that joined the event again is a new scanner.
     * A capture whose contact details were deleted (ADR-011) was already delivered: nothing to compare.
     */
    public boolean hasSameContentAs(Capture other) {
        return contact == null || other.contact == null
                || type == other.type
                && source == other.source
                && capturedAt.equals(other.capturedAt)
                && contact.equals(other.contact)
                && qualification.equals(other.qualification)
                && Objects.equals(consent, other.consent);
    }
}
