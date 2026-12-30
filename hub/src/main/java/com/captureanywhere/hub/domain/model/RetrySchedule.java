package com.captureanywhere.hub.domain.model;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/** When a capture is sent again after a temporary problem (ADR-015). */
public final class RetrySchedule {

    private static final Duration DELIVERY_PERIOD = Duration.ofHours(24);

    private RetrySchedule() {
    }

    /** Empty when the 24 hours are over. The last attempt is made at the very end of this period. */
    public static Optional<Instant> next(int failedAttempts, Instant receivedAt, Instant now) {
        Instant end = receivedAt.plus(DELIVERY_PERIOD);
        if (!now.isBefore(end)) {
            return Optional.empty();
        }
        Instant next = now.plus(switch (failedAttempts) {
            case 1 -> Duration.ofMinutes(1);
            case 2 -> Duration.ofMinutes(5);
            default -> Duration.ofHours(1);
        });
        return Optional.of(next.isBefore(end) ? next : end);
    }
}
