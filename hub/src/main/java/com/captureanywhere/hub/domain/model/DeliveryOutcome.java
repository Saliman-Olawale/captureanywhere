package com.captureanywhere.hub.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** What the hub writes after an attempt. The message of the CRM can quote personal data: it never goes to a log. */
public sealed interface DeliveryOutcome {

    UUID clientCaptureId();

    /** The capture leaves the outbox. */
    record Closed(
            UUID clientCaptureId,
            CaptureStatus status,
            String crmRecordId,
            ErrorReason reason,
            String crmMessage,
            List<FieldError> errors) implements DeliveryOutcome {

        @Override
        public String toString() {
            return "Closed[" + clientCaptureId + ", " + status + "]";
        }
    }

    /** The capture stays in the outbox. */
    record Postponed(UUID clientCaptureId, Instant nextAttempt, String crmMessage) implements DeliveryOutcome {

        @Override
        public String toString() {
            return "Postponed[" + clientCaptureId + ", " + nextAttempt + "]";
        }
    }
}
