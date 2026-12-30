package com.captureanywhere.hub.adapters.in.rest;

import com.captureanywhere.hub.domain.model.CaptureStatus;
import com.captureanywhere.hub.domain.model.ErrorReason;
import com.captureanywhere.hub.domain.model.FieldError;
import com.captureanywhere.hub.domain.model.SyncResult;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Answer for one capture. A field without a value is left out. The index is only given after a send. */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
record CaptureResult(
        Integer index,
        UUID clientCaptureId,
        CaptureStatus status,
        Instant deliveredAt,
        ErrorReason reason,
        List<FieldError> errors) {

    static CaptureResult of(Integer index, SyncResult result) {
        return new CaptureResult(index, result.clientCaptureId(), result.status(), result.deliveredAt(),
                result.reason(), result.errors());
    }
}
