package com.captureanywhere.hub.adapters.in.schedule;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.captureanywhere.hub.application.DeliverCaptures;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DeliveryWorkerTest {

    private final DeliverCaptures deliverCaptures = mock(DeliverCaptures.class);
    private final DeliveryWorker worker = new DeliveryWorker(deliverCaptures);

    @AfterEach
    void stop() {
        worker.stop();
    }

    @Test
    @DisplayName("the hub delivers at the time of the next attempt, then sleeps when nothing waits")
    void runsAtTheNextAttempt() {
        when(deliverCaptures.deliverDue())
                .thenReturn(Optional.of(Instant.now().plusMillis(200)))
                .thenReturn(Optional.empty());

        worker.wakeUp();

        verify(deliverCaptures, after(600).times(2)).deliverDue();
    }

    @Test
    @DisplayName("a new capture is delivered without waiting for the next attempt of the others")
    void runsAtOnce() {
        when(deliverCaptures.deliverDue()).thenReturn(Optional.of(Instant.now().plusSeconds(3600)));

        worker.wakeUp();
        worker.wakeUp();

        verify(deliverCaptures, timeout(1000).times(2)).deliverDue();
    }

    @Test
    @DisplayName("the phone does not wait for the CRM, and an error does not stop the worker")
    void doesNotBlock() {
        CountDownLatch crmIsSlow = new CountDownLatch(1);
        when(deliverCaptures.deliverDue()).thenAnswer(call -> {
            crmIsSlow.await();
            throw new IllegalStateException("the database is down");
        }).thenReturn(Optional.empty());

        Instant start = Instant.now();
        worker.wakeUp();
        worker.wakeUp();
        assertThat(Duration.between(start, Instant.now())).isLessThan(Duration.ofSeconds(1));

        crmIsSlow.countDown();
        verify(deliverCaptures, timeout(1000).times(2)).deliverDue();
    }
}
