package com.captureanywhere.hub.adapters.in.schedule;

import com.captureanywhere.hub.application.DeliverCaptures;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.server.context.WebServerInitializedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Sends the captures in the background, then sleeps until the next attempt: when nothing waits, the hub does not
 * question the database. A single thread, so that two versions of the same capture are never sent at the same time.
 */
@Component
public class DeliveryWorker {

    private static final Logger LOGGER = LoggerFactory.getLogger(DeliveryWorker.class);
    private static final Duration AFTER_A_FAILURE = Duration.ofMinutes(1);

    private final DeliverCaptures deliverCaptures;
    private final ScheduledExecutorService thread =
            Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform().name("delivery").daemon().factory());

    /** Only used by the thread above. */
    private Future<?> nextRun;

    DeliveryWorker(DeliverCaptures deliverCaptures) {
        this.deliverCaptures = deliverCaptures;
    }

    /** Captures can wait since the last time the hub was running. */
    @EventListener(WebServerInitializedEvent.class)
    void start() {
        wakeUp();
    }

    /** Returns at once: the phone does not wait for the CRM. */
    public void wakeUp() {
        thread.execute(this::run);
    }

    private void run() {
        if (nextRun != null) {
            nextRun.cancel(false);
            nextRun = null;
        }
        Instant next;
        try {
            next = deliverCaptures.deliverDue().orElse(null);
        } catch (RuntimeException e) {
            // For example, the database is down. The captures taken are sent again later (TakenCaptures).
            LOGGER.error("The delivery stopped: {}", e.getClass().getSimpleName());
            next = Instant.now().plus(AFTER_A_FAILURE);
        }
        if (next != null) {
            long delay = Math.max(0, Duration.between(Instant.now(), next).toMillis());
            nextRun = thread.schedule(this::run, delay, TimeUnit.MILLISECONDS);
        }
    }

    @PreDestroy
    void stop() {
        thread.shutdownNow();
    }
}
