package com.financeapp.financeapp.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Aggregated figures for the dashboard, computed server-side with {@link BigDecimal} so that
 * the client never has to add money with floating-point numbers.
 *
 * @param balance all-time income minus all-time expenses
 * @param totalIncome all-time income
 * @param totalExpense all-time expenses
 * @param weekIncome income dated within the last seven days (inclusive of future-dated entries)
 * @param weekExpense expenses dated within the last seven days (inclusive of future-dated entries)
 * @param monthly the last {@value com.financeapp.financeapp.service.FinancialSummaryService#MONTHS_IN_TREND}
 *                calendar months, oldest first, including months without activity
 * @param expensesThisMonth expenses of the current calendar month grouped by category, largest first
 */
public record SummaryResponse(BigDecimal balance, BigDecimal totalIncome, BigDecimal totalExpense,
                              BigDecimal weekIncome, BigDecimal weekExpense,
                              List<MonthlyTotal> monthly, List<CategoryTotal> expensesThisMonth) {

    /**
     * @param month calendar month in ISO format ({@code yyyy-MM})
     * @param income income in that month
     * @param expense expenses in that month
     */
    public record MonthlyTotal(String month, BigDecimal income, BigDecimal expense) {
    }

    /**
     * @param categoryId category identifier
     * @param categoryName category display name
     * @param total sum of the amounts in that category
     */
    public record CategoryTotal(Long categoryId, String categoryName, BigDecimal total) {
    }
}
