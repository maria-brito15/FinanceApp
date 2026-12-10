package com.financeapp.financeapp.models;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Direction of a money movement.
 *
 * <p>A transaction never stores its own direction: it is always derived from the
 * {@link Category} it belongs to. Amounts are therefore always stored as positive
 * values and the sign is applied when balances are computed.
 */
public enum TransactionType {

    /** Money received (salary, refunds, ...). Stored in the database as {@code "entrada"}. */
    INCOME("entrada", "income"),

    /** Money spent (rent, food, ...). Stored in the database as {@code "saida"}. */
    EXPENSE("saida", "expense");

    private final String persistedValue;
    private final String jsonValue;

    TransactionType(String persistedValue, String jsonValue) {
        this.persistedValue = persistedValue;
        this.jsonValue = jsonValue;
    }

    /** @return the literal stored in the {@code categories.type} column */
    public String persistedValue() {
        return persistedValue;
    }

    /** @return the lower-case name used in API payloads ({@code "income"} / {@code "expense"}) */
    @JsonValue
    public String jsonValue() {
        return jsonValue;
    }

    /**
     * Resolves the type stored in {@code categories.type}.
     *
     * @param persistedValue the database literal
     * @return the matching type
     * @throws IllegalArgumentException if the literal is not a known category type
     */
    public static TransactionType fromPersistedValue(String persistedValue) {
        for (TransactionType type : values()) {
            if (type.persistedValue.equals(persistedValue)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown category type: " + persistedValue);
    }
}
