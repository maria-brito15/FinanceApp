package com.financeapp.financeapp.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

/**
 * A label that classifies a {@link Transaction} and decides whether it is an income or an expense.
 *
 * <p>Categories are shared by all users and are created once by
 * {@link com.financeapp.financeapp.seeders.CategorySeeder}. The {@code type} column keeps the
 * Portuguese literals {@code "entrada"} / {@code "saida"} for compatibility with existing
 * databases; use {@link #getTransactionType()} instead of comparing the raw string.
 */
@Entity
@Table(name = "categories")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "category_seq")
    @SequenceGenerator(name = "category_seq", sequenceName = "category_sequence", allocationSize = 1)
    private Long id;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(nullable = false, length = 10)
    private String type;

    protected Category() {
        // required by JPA
    }

    /**
     * Creates a category.
     *
     * @param name display name, at most 50 characters
     * @param type whether transactions in this category are income or expenses
     */
    public Category(String name, TransactionType type) {
        this.name = name;
        this.type = type.persistedValue();
    }

    public Long getId() { return id; }

    public String getName() { return name; }

    /**
     * @return the direction of money movements in this category
     * @throws IllegalArgumentException if the stored literal is corrupted
     */
    public TransactionType getTransactionType() {
        return TransactionType.fromPersistedValue(type);
    }
}
