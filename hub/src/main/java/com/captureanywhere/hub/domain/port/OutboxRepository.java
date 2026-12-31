package com.captureanywhere.hub.domain.port;

import com.captureanywhere.hub.domain.model.DeliveryOutcome;
import com.captureanywhere.hub.domain.model.TakenCaptures;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** The captures that wait to be sent to a CRM (ADR-004, ADR-015). */
public interface OutboxRepository {

    /** Captures due of one organisation. Two calls at the same time never return the same capture. */
    Optional<TakenCaptures> takeDue();

    /** A capture edited since it was taken is left unchanged: its new content is still to send. */
    void save(TakenCaptures taken, List<DeliveryOutcome> outcomes);

    /** Empty when nothing waits. */
    Optional<Instant> nextAttempt();
}
