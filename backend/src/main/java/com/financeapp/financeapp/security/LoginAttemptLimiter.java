package com.financeapp.financeapp.security;

import com.financeapp.financeapp.exception.TooManyRequestsException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory brute-force protection for login.
 *
 * <p>Each key (for example "e-mail + client address") may fail {@code max} times; the
 * {@code max}-th failure blocks the key for the configured lock period, during which
 * {@link #check} throws {@link TooManyRequestsException}. A successful login clears the key.
 * Counters are kept per instance and are lost on restart, which is acceptable for throttling
 * (an attacker cannot force a restart) but means limits are per node when running several.
 */
@Component
public class LoginAttemptLimiter {

    private static final int PURGE_THRESHOLD = 10_000;

    private static final class Entry {
        int failures;
        Instant windowStart;
        Instant lockedUntil;
    }

    private final ConcurrentHashMap<String, Entry> entries = new ConcurrentHashMap<>();
    private final Duration lockDuration;
    private final Clock clock;

    public LoginAttemptLimiter(@Value("${app.auth.login-lock-minutes}") long lockMinutes, Clock clock) {
        this.lockDuration = Duration.ofMinutes(lockMinutes);
        this.clock = clock;
    }

    /**
     * @param key attempt bucket
     * @throws TooManyRequestsException if the key is currently blocked
     */
    public void check(String key) {
        Entry entry = entries.get(key);
        if (entry == null) {
            return;
        }
        synchronized (entry) {
            Instant now = clock.instant();
            if (entry.lockedUntil != null && now.isBefore(entry.lockedUntil)) {
                throw new TooManyRequestsException(Duration.between(now, entry.lockedUntil).toSeconds() + 1);
            }
        }
    }

    /**
     * Records a failed attempt.
     *
     * @param key attempt bucket
     * @param max failures tolerated before the key is blocked
     */
    public void failure(String key, int max) {
        if (entries.size() > PURGE_THRESHOLD) {
            purgeExpired();
        }
        Entry entry = entries.computeIfAbsent(key, k -> new Entry());
        synchronized (entry) {
            Instant now = clock.instant();
            boolean stale = entry.windowStart == null
                    || now.isAfter(entry.windowStart.plus(lockDuration))
                    || (entry.lockedUntil != null && !now.isBefore(entry.lockedUntil));
            if (stale) {
                entry.failures = 0;
                entry.windowStart = now;
                entry.lockedUntil = null;
            }
            entry.failures++;
            if (entry.failures >= max) {
                entry.lockedUntil = now.plus(lockDuration);
            }
        }
    }

    /** Forgets a key after a successful login. */
    public void reset(String key) {
        entries.remove(key);
    }

    private void purgeExpired() {
        Instant now = clock.instant();
        entries.entrySet().removeIf(e -> e.getValue().windowStart != null
                && now.isAfter(e.getValue().windowStart.plus(lockDuration)));
    }
}
