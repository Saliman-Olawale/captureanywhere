package com.captureanywhere.hub.application;

import com.captureanywhere.hub.domain.model.Event;
import com.captureanywhere.hub.domain.model.SyncResult;
import com.captureanywhere.hub.domain.port.CaptureRepository;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Tells a phone what became of its captures: the hub answers RECEIVED before the CRM has them (ADR-015). */
public class ReadCaptureStatuses {

    private final CaptureRepository captures;

    public ReadCaptureStatuses(CaptureRepository captures) {
        this.captures = captures;
    }

    /** An id that is unknown for this event is left out: the phone sends that capture again. */
    public List<SyncResult> read(Event event, Collection<UUID> clientCaptureIds) {
        return captures.findResults(event, clientCaptureIds);
    }
}
