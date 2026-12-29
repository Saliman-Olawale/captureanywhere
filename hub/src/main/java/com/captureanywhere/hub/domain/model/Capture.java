package com.captureanywhere.hub.domain.model;

import java.time.Instant;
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
}
