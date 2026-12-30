package com.captureanywhere.hub.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RetryScheduleTest {

    private static final Instant RECEIVED = Instant.parse("2027-01-20T10:30:00Z");

    @ParameterizedTest(name = "TC-37-12 after {0} failed attempts, the hub waits {1}")
    @CsvSource({"1, PT1M", "2, PT5M", "3, PT1H", "10, PT1H"})
    void waitsLongerAndLonger(int failedAttempts, Duration wait) {
        Instant now = RECEIVED.plusSeconds(30);

        assertThat(RetrySchedule.next(failedAttempts, RECEIVED, now)).contains(now.plus(wait));
    }

    @Test
    @DisplayName("TC-37-16 at 23 h 59 min the capture still waits, for a last attempt at 24 h")
    void endsWithALastAttempt() {
        Instant now = RECEIVED.plus(Duration.ofHours(24)).minusSeconds(60);

        assertThat(RetrySchedule.next(26, RECEIVED, now)).contains(RECEIVED.plus(Duration.ofHours(24)));
    }

    @Test
    @DisplayName("TC-37-16 at 24 h the hub stops")
    void stopsAfterADay() {
        assertThat(RetrySchedule.next(27, RECEIVED, RECEIVED.plus(Duration.ofHours(24)))).isEmpty();
    }
}
