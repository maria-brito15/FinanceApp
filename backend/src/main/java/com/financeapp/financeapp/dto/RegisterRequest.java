package com.financeapp.financeapp.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload of {@code POST /auth/register}.
 *
 * @param username unique display name (max 50 characters)
 * @param email unique e-mail address (max 100 characters)
 * @param password clear-text password, 8 to 72 characters (72 is BCrypt's input limit)
 */
public record RegisterRequest(
        @NotBlank(message = "Informe o nome de usuário.")
        @Size(max = 50, message = "O nome de usuário deve ter no máximo 50 caracteres.")
        String username,

        @NotBlank(message = "Informe o e-mail.")
        @Email(message = "Informe um e-mail válido.")
        @Size(max = 100, message = "O e-mail deve ter no máximo 100 caracteres.")
        String email,

        @NotBlank(message = "Informe a senha.")
        @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres.")
        String password) {
}
