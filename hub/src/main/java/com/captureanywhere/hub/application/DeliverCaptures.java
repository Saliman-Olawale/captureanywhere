package com.captureanywhere.hub.application;

import com.captureanywhere.hub.domain.model.Capture;
import com.captureanywhere.hub.domain.model.CaptureStatus;
import com.captureanywhere.hub.domain.model.DeliveryOutcome;
import com.captureanywhere.hub.domain.model.DeliveryOutcome.Closed;
import com.captureanywhere.hub.domain.model.DeliveryOutcome.Postponed;
import com.captureanywhere.hub.domain.model.DeliveryResult;
import com.captureanywhere.hub.domain.model.DeliveryResult.Delivered;
import com.captureanywhere.hub.domain.model.DeliveryResult.ReadyToExport;
import com.captureanywhere.hub.domain.model.DeliveryResult.Rejected;
import com.captureanywhere.hub.domain.model.DeliveryResult.Retry;
import com.captureanywhere.hub.domain.model.ErrorReason;
import com.captureanywhere.hub.domain.model.RetrySchedule;
import com.captureanywhere.hub.domain.model.TakenCaptures;
import com.captureanywhere.hub.domain.model.TakenCaptures.Waiting;
import com.captureanywhere.hub.domain.port.CrmConnectionRepository;
import com.captureanywhere.hub.domain.port.CrmPort;
import com.captureanywhere.hub.domain.port.OutboxRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Sends the captures of the outbox to the CRM of each organisation (ADR-015). */
public class DeliverCaptures {

    private static final Logger LOGGER = LoggerFactory.getLogger(DeliverCaptures.class);
    private static final int ATTEMPTS_BEFORE_ALERT = 5;

    private final OutboxRepository outbox;
    private final CrmConnectionRepository connections;
    private final CrmAdapterRegistry crms;

    public DeliverCaptures(OutboxRepository outbox, CrmConnectionRepository connections, CrmAdapterRegistry crms) {
        this.outbox = outbox;
        this.connections = connections;
        this.crms = crms;
    }

    /** Sends everything that is due. Returns the time of the next attempt, empty when nothing waits. */
    public Optional<Instant> deliverDue() {
        for (Optional<TakenCaptures> taken = outbox.takeDue(); taken.isPresent(); taken = outbox.takeDue()) {
            deliver(taken.get());
        }
        return outbox.nextAttempt();
    }

    /** No transaction here: the database must not wait for the CRM. */
    private void deliver(TakenCaptures taken) {
        Map<UUID, Waiting> waiting = taken.captures().stream()
                .collect(Collectors.toMap(capture -> capture.capture().clientCaptureId(), Function.identity()));
        List<DeliveryResult> results = send(taken);
        outbox.save(taken, results.stream()
                .map(result -> outcome(result, waiting.get(result.clientCaptureId())))
                .toList());
        alertAdministrator(taken, results, waiting);
    }

    private List<DeliveryResult> send(TakenCaptures taken) {
        List<Capture> captures = taken.captures().stream().map(Waiting::capture).toList();
        try {
            CrmPort crm = crms.find(taken.crmType())
                    .orElseThrow(() -> new IllegalStateException("No adapter for " + taken.crmType()));
            return crm.deliver(connections.find(taken.organisationId()).orElse(null), captures);
        } catch (RuntimeException e) {
            // For example a missing encryption key: the captures are good, so they wait.
            return captures.stream()
                    .<DeliveryResult>map(capture -> new Retry(capture.clientCaptureId(), e.toString(), true))
                    .toList();
        }
    }

    private static DeliveryOutcome outcome(DeliveryResult result, Waiting waiting) {
        UUID id = result.clientCaptureId();
        return switch (result) {
            case Delivered delivered ->
                    new Closed(id, CaptureStatus.IN_CRM, delivered.crmRecordId(), null, null, List.of());
            case ReadyToExport ready ->
                    new Closed(id, CaptureStatus.READY_TO_EXPORT, null, null, null, List.of());
            case Rejected rejected ->
                    new Closed(id, CaptureStatus.ERROR, null, rejected.reason(), rejected.crmMessage(), rejected.errors());
            case Retry retry -> RetrySchedule.next(waiting.failedAttempts() + 1, waiting.receivedAt(), Instant.now())
                    .<DeliveryOutcome>map(next -> new Postponed(id, next, retry.crmMessage()))
                    .orElseGet(() -> new Closed(id, CaptureStatus.ERROR, null,
                            ErrorReason.DELIVERY_EXPIRED, retry.crmMessage(), List.of()));
        };
    }

    /** After five failed attempts, or at once when the CRM refuses the hub: trying again does not repair that. */
    private static void alertAdministrator(
            TakenCaptures taken, List<DeliveryResult> results, Map<UUID, Waiting> waiting) {
        long blocked = results.stream()
                .filter(result -> result instanceof Retry retry && (retry.accessRefused()
                        || waiting.get(retry.clientCaptureId()).failedAttempts() + 1 >= ATTEMPTS_BEFORE_ALERT))
                .count();
        if (blocked > 0) {
            LOGGER.warn("ALERT organisation {}: {} captures cannot be sent to {}",
                    taken.organisationId(), blocked, taken.crmType());
        }
    }
}
