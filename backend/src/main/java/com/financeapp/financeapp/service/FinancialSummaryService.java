package com.financeapp.financeapp.service;

import com.financeapp.financeapp.dto.SummaryResponse;
import com.financeapp.financeapp.dto.SummaryResponse.CategoryTotal;
import com.financeapp.financeapp.dto.SummaryResponse.MonthlyTotal;
import com.financeapp.financeapp.models.Category;
import com.financeapp.financeapp.models.Transaction;
import com.financeapp.financeapp.models.TransactionType;
import com.financeapp.financeapp.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Computes the dashboard figures.
 *
 * <p>This is the single place where income and expenses are combined into a balance. Semantics
 * (unchanged from the former client-side computation): the balance is the sum of all income minus
 * the sum of all expenses, and the "week" window includes everything dated at or after
 * {@code now - 7 days}, with no upper bound.
 */
@Service
public class FinancialSummaryService {

    /** Number of calendar months, current one included, returned in the trend series. */
    public static final int MONTHS_IN_TREND = 6;

    private final TransactionRepository transactionRepository;
    private final Clock clock;

    public FinancialSummaryService(TransactionRepository transactionRepository, Clock clock) {
        this.transactionRepository = transactionRepository;
        this.clock = clock;
    }

    /**
     * @param userId owner whose transactions are aggregated
     * @return balance, weekly totals, a monthly series and this month's expenses by category
     */
    @Transactional(readOnly = true)
    public SummaryResponse summarize(Long userId) {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime weekStart = now.minusDays(7);
        YearMonth currentMonth = YearMonth.from(now);

        BigDecimal income = BigDecimal.ZERO;
        BigDecimal expense = BigDecimal.ZERO;
        BigDecimal weekIncome = BigDecimal.ZERO;
        BigDecimal weekExpense = BigDecimal.ZERO;

        Map<YearMonth, BigDecimal[]> months = new LinkedHashMap<>();
        for (int i = MONTHS_IN_TREND - 1; i >= 0; i--) {
            months.put(currentMonth.minusMonths(i), new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO});
        }
        Map<Long, CategoryTotal> byCategory = new LinkedHashMap<>();

        for (Transaction tx : transactionRepository.findByUserIdOrderByDateTimeDescIdDesc(userId)) {
            Category category = tx.getCategory();
            boolean isIncome = category.getTransactionType() == TransactionType.INCOME;
            BigDecimal amount = tx.getAmount();
            boolean inWeek = !tx.getDateTime().isBefore(weekStart);
            YearMonth month = YearMonth.from(tx.getDateTime());

            if (isIncome) {
                income = income.add(amount);
                if (inWeek) weekIncome = weekIncome.add(amount);
            } else {
                expense = expense.add(amount);
                if (inWeek) weekExpense = weekExpense.add(amount);
            }

            BigDecimal[] bucket = months.get(month);
            if (bucket != null) {
                int slot = isIncome ? 0 : 1;
                bucket[slot] = bucket[slot].add(amount);
            }
            if (!isIncome && month.equals(currentMonth)) {
                byCategory.merge(category.getId(), new CategoryTotal(category.getId(), category.getName(), amount),
                        (a, b) -> new CategoryTotal(a.categoryId(), a.categoryName(), a.total().add(b.total())));
            }
        }

        List<MonthlyTotal> monthly = new ArrayList<>();
        months.forEach((month, totals) -> monthly.add(new MonthlyTotal(month.toString(), totals[0], totals[1])));
        List<CategoryTotal> expenses = byCategory.values().stream()
                .sorted(Comparator.comparing(CategoryTotal::total).reversed())
                .toList();

        return new SummaryResponse(income.subtract(expense), income, expense, weekIncome, weekExpense,
                monthly, expenses);
    }
}
