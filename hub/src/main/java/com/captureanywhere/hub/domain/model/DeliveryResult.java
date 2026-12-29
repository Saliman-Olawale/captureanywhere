package com.captureanywhere.hub.domain.model;

import java.util.UUID;

/**
 * What a CRM did with one capture (ADR-014). The list of outcomes is closed: a switch that forgets one
 * does not compile.
 */
public sealed interface DeliveryResult {

    UUID clientCaptureId();

    /** The CRM has the capture. */
    record Delivered(UUID clientCaptureId, String crmRecordId) implements DeliveryResult {
    }

    /** No CRM is connected: the organisation downloads the capture. */
    record ReadyToExport(UUID clientCaptureId) implements DeliveryResult {
    }

    /** The CRM refuses the data: a person has to correct it. */
    record Rejected(UUID clientCaptureId, ErrorReason reason, String crmMessage) implements DeliveryResult {

        /** The message of a CRM can quote personal data. */
        @Override
        public String toString() {
            return "Rejected[" + clientCaptureId + ", " + reason + "]";
        }
    }

    /** Temporary problem, such as the network or a quota: the hub sends the capture again. */
    record Retry(UUID clientCaptureId, String crmMessage) implements DeliveryResult {

        /** The message of a CRM can quote personal data. */
        @Override
        public String toString() {
            return "Retry[" + clientCaptureId + "]";
        }
    }
}
