package com.financeapp.financeapp.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A single money movement owned by exactly one {@link User}.
 *
 * <p>Invariants: the amount is a positive value with at most two decimals (column
 * {@code NUMERIC(15,2)}); whether it increases or decreases the balance is decided by the
 * {@link Category}, never by the sign of the amount.
 */
@Entity
@Table(name = "transactions", indexes = @Index(name = "idx_transactions_user_date", columnList = "user_id, date"))
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "transaction_seq")
    @SequenceGenerator(name = "transaction_seq", sequenceName = "transaction_sequence", allocationSize = 1)
    private Long id;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, name = "date")
    private LocalDateTime dateTime;

    @Column(nullable = false, name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    protected Transaction() {
        // required by JPA
    }

    /**
     * @param user owner of the transaction
     * @param category classification that determines income versus expense
     * @param title short description, at most 100 characters
     * @param amount positive amount with at most two decimals
     * @param dateTime moment the movement happened
     */
    public Transaction(User user, Category category, String title, BigDecimal amount, LocalDateTime dateTime) {
        this.user = user;
        this.category = category;
        this.title = title;
        this.amount = amount;
        this.dateTime = dateTime;
    }

    public Long getId() { return id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public LocalDateTime getDateTime() { return dateTime; }
    public void setDateTime(LocalDateTime dateTime) { this.dateTime = dateTime; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public User getUser() { return user; }

    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
}
