package com.financeapp.financeapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload of {@code POST /auth/reset-password}.
 *
 * @param token the secret from the e-mail link
 * @param newPassword 8 to 72 characters
 */
public record ResetPasswordRequest(
        @NotBlank(message = "Link inválido.") String token,
        @NotBlank(message = "Informe a nova senha.")
        @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres.")
        String newPassword) {
}
