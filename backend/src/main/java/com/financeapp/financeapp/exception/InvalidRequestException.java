package com.financeapp.financeapp.exception;

/** Thrown when a well-formed request violates a business rule (HTTP 400). */
public class InvalidRequestException extends RuntimeException {
    public InvalidRequestException(String message) {
        super(message);
    }
}
