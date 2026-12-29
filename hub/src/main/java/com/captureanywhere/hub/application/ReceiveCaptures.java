package com.captureanywhere.hub.application;

import com.captureanywhere.hub.domain.model.Capture;
import com.captureanywhere.hub.domain.model.ErrorReason;
import com.captureanywhere.hub.domain.model.FieldError;
import com.captureanywhere.hub.domain.model.FieldErrorCode;
import com.captureanywhere.hub.domain.model.StoredCapture;
import com.captureanywhere.hub.domain.model.SyncResult;
import com.captureanywhere.hub.domain.port.CaptureRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/** Saves the captures sent by a phone. The same capture can arrive twice: it is saved once (ADR-004). */
public class ReceiveCaptures {

    private final CaptureRepository captures;

    public ReceiveCaptures(CaptureRepository captures) {
        this.captures = captures;
    }

    /** One result per capture, in the same order. The batch is saved entirely, or not at all. */
    @Transactional
    public List<SyncResult> receive(List<Capture> batch) {
        Map<UUID, SyncResult> results = new HashMap<>();
        // Sorted: two requests with the same captures wait for each other instead of blocking each other.
        Map<UUID, Capture> pending = new TreeMap<>();
        for (Capture capture : batch) {
            Capture previous = pending.putIfAbsent(capture.clientCaptureId(), capture);
            if (previous != null && !previous.hasSameContentAs(capture)) {
                results.put(capture.clientCaptureId(), refuse(capture, FieldErrorCode.DUPLICATE_IN_BATCH));
            }
        }
        pending.keySet().removeAll(results.keySet());

        Set<UUID> saved = captures.saveNew(pending.values());
        saved.forEach(id -> results.put(id, SyncResult.received(id)));
        pending.keySet().removeAll(saved);

        List<Capture> toSendAgain = new ArrayList<>();
        for (StoredCapture stored : captures.findAndLock(pending.keySet())) {
            Capture capture = pending.get(stored.capture().clientCaptureId());
            UUID id = capture.clientCaptureId();
            if (!stored.capture().event().id().equals(capture.event().id())) {
                results.put(id, refuse(capture, FieldErrorCode.ID_NOT_AVAILABLE));
            } else if (mustBeSentAgain(capture, stored)) {
                toSendAgain.add(capture);
                results.put(id, SyncResult.received(id));
            } else {
                results.put(id, stored.result());
            }
        }
        captures.sendAgain(toSendAgain);

        return batch.stream().map(capture -> results.get(capture.clientCaptureId())).toList();
    }

    /** New content, or a delivery that never worked for 24 hours (ADR-015). */
    private static boolean mustBeSentAgain(Capture capture, StoredCapture stored) {
        return !stored.capture().hasSameContentAs(capture)
                || stored.result().reason() == ErrorReason.DELIVERY_EXPIRED;
    }

    private static SyncResult refuse(Capture capture, FieldErrorCode code) {
        return SyncResult.invalid(capture.clientCaptureId(), List.of(new FieldError("clientCaptureId", code)));
    }
}
