package com.captureanywhere.hub.domain.port;

import com.captureanywhere.hub.domain.model.Capture;
import com.captureanywhere.hub.domain.model.CaptureStatus;
import com.captureanywhere.hub.domain.model.Event;
import com.captureanywhere.hub.domain.model.StoredCapture;
import com.captureanywhere.hub.domain.model.SyncResult;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface CaptureRepository {

    /**
     * Captures of one event, in the order of the scans. A null status means every status.
     * A capture whose contact details were deleted is left out (ADR-011).
     */
    List<Capture> findByEvent(Event event, CaptureStatus status);

    /** Last answer of the captures of this event. An id of another event is left out, like an unknown one. */
    List<SyncResult> findResults(Event event, Collection<UUID> clientCaptureIds);

    /**
     * Saves the captures whose id is new, each with its outbox row: the hub sends what is in the outbox (ADR-004).
     * Returns the ids it saved. An id that already exists, even for another event, is left unchanged.
     */
    Set<UUID> saveNew(Collection<Capture> captures);

    /** Nobody else can change these captures until the end of the transaction. */
    List<StoredCapture> findAndLock(Collection<UUID> clientCaptureIds);

    /** Replaces the content, clears the last result and puts the captures back in the outbox. */
    void sendAgain(Collection<Capture> captures);
}
