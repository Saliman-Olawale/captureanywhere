package com.captureanywhere.hub.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Answer of the hub for one capture. The delivery time, the reason and the errors depend on the status. */
public record SyncResult(
        UUID clientCaptureId,
        CaptureStatus status,
        Instant deliveredAt,
        ErrorReason reason,
        List<FieldError> errors) {

    public static SyncResult received(UUID clientCaptureId) {
        return new SyncResult(clientCaptureId, CaptureStatus.RECEIVED, null, null, List.of());
    }

    public static SyncResult invalid(UUID clientCaptureId, List<FieldError> errors) {
        return new SyncResult(clientCaptureId, CaptureStatus.ERROR, null, ErrorReason.INVALID_DATA, errors);
    }
}
