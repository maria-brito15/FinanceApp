package com.financeapp.financeapp.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Payload of {@code POST /auth/login}.
 *
 * @param email e-mail the account was registered with (case-insensitive)
 * @param password clear-text password
 */
public record LoginRequest(
        @NotBlank(message = "Informe o e-mail.") String email,
        @NotBlank(message = "Informe a senha.") String password) {
}
