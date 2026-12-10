package com.financeapp.financeapp.dto;

import jakarta.validation.constraints.NotBlank;

/** Payload of {@code POST /auth/verify-email}: the secret from the e-mail link. */
public record TokenRequest(@NotBlank(message = "Link inválido.") String token) {
}
