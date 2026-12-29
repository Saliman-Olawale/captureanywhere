package com.captureanywhere.hub.domain.port;

import com.captureanywhere.hub.domain.model.Capture;
import com.captureanywhere.hub.domain.model.CaptureStatus;
import com.captureanywhere.hub.domain.model.Event;
import java.util.List;

public interface CaptureRepository {

    /**
     * Captures of one event, in the order of the scans. A null status means every status.
     * A capture whose contact details were deleted is left out (ADR-011).
     */
    List<Capture> findByEvent(Event event, CaptureStatus status);
}
