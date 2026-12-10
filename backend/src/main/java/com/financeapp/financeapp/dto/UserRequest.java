package com.financeapp.financeapp.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * Payload of {@code POST /api/user/edit}. A {@code null} field means "leave unchanged".
 *
 * @param username new username, or {@code null}
 * @param email new e-mail address, or {@code null}
 */
public record UserRequest(
        @Size(max = 50, message = "O nome de usuário deve ter no máximo 50 caracteres.")
        String username,

        @Email(message = "Informe um e-mail válido.")
        @Size(max = 100, message = "O e-mail deve ter no máximo 100 caracteres.")
        String email) {
}
