package com.financeapp.financeapp.exception;

/**
 * Thrown when a login attempt fails (HTTP 401).
 *
 * <p>Deliberately carries a single generic message so a caller cannot tell an unknown e-mail
 * from a wrong password.
 */
public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super("E-mail ou senha incorretos.");
    }
}
