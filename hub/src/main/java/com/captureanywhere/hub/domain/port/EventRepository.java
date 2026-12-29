package com.captureanywhere.hub.domain.port;

import java.util.Optional;
import java.util.UUID;

import com.captureanywhere.hub.domain.model.Event;

public interface EventRepository {

    /** Empty when the event does not exist, or belongs to another organisation. */
    Optional<Event> find(UUID eventId, UUID organisationId);
}
