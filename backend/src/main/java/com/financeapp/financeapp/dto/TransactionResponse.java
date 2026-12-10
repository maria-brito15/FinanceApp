package com.financeapp.financeapp.dto;

import com.financeapp.financeapp.models.Transaction;
import com.financeapp.financeapp.models.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * API view of a {@link Transaction}.
 *
 * @param id transaction identifier
 * @param title description
 * @param amount always positive; see {@code type} for its direction
 * @param dateTime when the movement happened
 * @param categoryId category identifier
 * @param categoryName category display name
 * @param type {@code income} or {@code expense}, derived from the category
 */
public record TransactionResponse(Long id, String title, BigDecimal amount, LocalDateTime dateTime,
                                  Long categoryId, String categoryName, TransactionType type) {

    /** Maps an entity whose category is already loaded. */
    public static TransactionResponse from(Transaction tx) {
        return new TransactionResponse(tx.getId(), tx.getTitle(), tx.getAmount(), tx.getDateTime(),
                tx.getCategory().getId(), tx.getCategory().getName(), tx.getCategory().getTransactionType());
    }
}
