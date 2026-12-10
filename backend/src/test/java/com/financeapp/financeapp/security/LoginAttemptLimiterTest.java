package com.financeapp.financeapp.security;

import com.financeapp.financeapp.exception.TooManyRequestsException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginAttemptLimiterTest {

    /** Clock the test can move forward. */
    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-12-10T12:00:00Z");
        void advance(Duration d) { now = now.plus(d); }
        @Override public ZoneId getZone() { return ZoneId.of("UTC"); }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    private final MutableClock clock = new MutableClock();
    private final LoginAttemptLimiter limiter = new LoginAttemptLimiter(15, clock);

    @Test
    void blocksAfterMaxFailuresAndReportsRetryAfter() {
        for (int i = 0; i < 4; i++) limiter.failure("k", 5);
        assertThatCode(() -> limiter.check("k")).doesNotThrowAnyException();

        limiter.failure("k", 5);
        assertThatThrownBy(() -> limiter.check("k"))
                .isInstanceOfSatisfying(TooManyRequestsException.class,
                        e -> assertThat(e.getRetryAfterSeconds()).isBetween(14L * 60, 15L * 60 + 1));
    }

    @Test
    void unblocksAfterTheLockPeriod() {
        for (int i = 0; i < 5; i++) limiter.failure("k", 5);
        clock.advance(Duration.ofMinutes(15).plusSeconds(1));
        assertThatCode(() -> limiter.check("k")).doesNotThrowAnyException();
        limiter.failure("k", 5); // counting starts over
        assertThatCode(() -> limiter.check("k")).doesNotThrowAnyException();
    }

    @Test
    void successResetsTheCounterAndKeysAreIndependent() {
        for (int i = 0; i < 4; i++) limiter.failure("a", 5);
        limiter.reset("a");
        limiter.failure("a", 5);
        assertThatCode(() -> limiter.check("a")).doesNotThrowAnyException();

        for (int i = 0; i < 5; i++) limiter.failure("b", 5);
        assertThatThrownBy(() -> limiter.check("b")).isInstanceOf(TooManyRequestsException.class);
        assertThatCode(() -> limiter.check("a")).doesNotThrowAnyException();
    }

    @Test
    void failuresOutsideTheWindowDoNotAccumulate() {
        for (int i = 0; i < 4; i++) limiter.failure("k", 5);
        clock.advance(Duration.ofMinutes(16));
        limiter.failure("k", 5);
        assertThatCode(() -> limiter.check("k")).doesNotThrowAnyException();
    }
}
