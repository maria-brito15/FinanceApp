package com.financeapp.financeapp.exception;

/** Thrown when a client is temporarily blocked after too many failed attempts (HTTP 429). */
public class TooManyRequestsException extends RuntimeException {

    private final long retryAfterSeconds;

    public TooManyRequestsException(long retryAfterSeconds) {
        super("Muitas tentativas. Tente novamente em alguns minutos.");
        this.retryAfterSeconds = retryAfterSeconds;
    }

    /** @return how long the client should wait, sent in the {@code Retry-After} header */
    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
