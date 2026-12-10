package com.financeapp.financeapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload of {@code POST /api/user/password}.
 *
 * @param currentPassword the existing password, required to prove it is really the owner
 * @param newPassword 8 to 72 characters
 */
public record ChangePasswordRequest(
        @NotBlank(message = "Informe a senha atual.") String currentPassword,
        @NotBlank(message = "Informe a nova senha.")
        @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres.")
        String newPassword) {
}
