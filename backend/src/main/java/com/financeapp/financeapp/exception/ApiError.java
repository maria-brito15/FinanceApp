package com.financeapp.financeapp.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

/**
 * Uniform error body returned by every failing endpoint.
 *
 * @param error human-readable, user-facing message (never a stack trace or internal detail)
 * @param fieldErrors per-field validation messages, present only for HTTP 400 validation failures
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(String error, Map<String, String> fieldErrors) {

    public static ApiError of(String error) {
        return new ApiError(error, null);
    }
}
