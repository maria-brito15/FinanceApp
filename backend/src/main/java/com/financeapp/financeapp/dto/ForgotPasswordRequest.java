package com.financeapp.financeapp.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Payload of {@code POST /auth/forgot-password}. */
public record ForgotPasswordRequest(
        @NotBlank(message = "Informe o e-mail.") @Email(message = "Informe um e-mail válido.") String email) {
}
