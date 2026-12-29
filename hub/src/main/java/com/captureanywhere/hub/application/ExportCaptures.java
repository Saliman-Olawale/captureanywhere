package com.captureanywhere.hub.application;

import com.captureanywhere.hub.domain.model.Capture;
import com.captureanywhere.hub.domain.model.CaptureStatus;
import com.captureanywhere.hub.domain.port.CaptureRepository;
import com.captureanywhere.hub.domain.port.EventRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Gives an organisation the captures of one of its events, whatever its CRM (CA-40). */
public class ExportCaptures {

    private final EventRepository events;
    private final CaptureRepository captures;

    public ExportCaptures(EventRepository events, CaptureRepository captures) {
        this.events = events;
        this.captures = captures;
    }

    /** Empty when the organisation has no such event. A null status means every status. */
    public Optional<List<Capture>> export(UUID organisationId, UUID eventId, CaptureStatus status) {
        return events.find(eventId, organisationId).map(event -> captures.findByEvent(event, status));
    }
}
