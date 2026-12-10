package com.financeapp.financeapp.exception;

/** Thrown when a unique value (e-mail, username) is already taken (HTTP 409). */
public class DuplicateResourceException extends RuntimeException {
    public DuplicateResourceException(String message) {
        super(message);
    }
}
