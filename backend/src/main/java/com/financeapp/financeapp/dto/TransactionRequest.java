package com.financeapp.financeapp.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Payload for creating or replacing a transaction. The owner is always the authenticated user
 * and cannot be supplied by the client.
 *
 * @param categoryId an existing category; it decides whether the transaction is income or expense
 * @param title short description, at most 100 characters
 * @param amount positive amount with at most 13 integer and 2 fraction digits
 * @param dateTime when the movement happened; defaults to "now" on creation and to the current
 *                 value on update when omitted
 */
public record TransactionRequest(
        @NotNull(message = "Selecione uma categoria.")
        Long categoryId,

        @NotBlank(message = "Informe uma descrição.")
        @Size(max = 100, message = "A descrição deve ter no máximo 100 caracteres.")
        String title,

        @NotNull(message = "Informe o valor.")
        @DecimalMin(value = "0.01", message = "O valor deve ser maior que zero.")
        @Digits(integer = 13, fraction = 2, message = "O valor aceita no máximo 2 casas decimais.")
        BigDecimal amount,

        LocalDateTime dateTime) {
}
