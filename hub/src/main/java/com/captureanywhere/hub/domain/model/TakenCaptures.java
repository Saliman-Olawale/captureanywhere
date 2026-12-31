package com.captureanywhere.hub.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Captures of one organisation, taken from the outbox to be sent. Nobody else takes them before takenUntil: if the hub
 * stops in the middle, they are sent again after this time.
 */
public record TakenCaptures(UUID organisationId, CrmType crmType, Instant takenUntil, List<Waiting> captures) {

    /** The failed attempts count from the reception: a resend starts again at zero. */
    public record Waiting(Capture capture, int failedAttempts, Instant receivedAt) {
    }
}
