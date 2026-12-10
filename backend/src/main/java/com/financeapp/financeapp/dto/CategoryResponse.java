package com.financeapp.financeapp.dto;

import com.financeapp.financeapp.models.Category;
import com.financeapp.financeapp.models.TransactionType;

/**
 * API view of a {@link Category}.
 *
 * @param id category identifier
 * @param name display name
 * @param type {@code income} or {@code expense}
 */
public record CategoryResponse(Long id, String name, TransactionType type) {

    public static CategoryResponse from(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.getTransactionType());
    }
}
