package com.financeapp.financeapp.service;

import com.financeapp.financeapp.dto.SummaryResponse;
import com.financeapp.financeapp.models.Category;
import com.financeapp.financeapp.models.Transaction;
import com.financeapp.financeapp.models.TransactionType;
import com.financeapp.financeapp.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FinancialSummaryServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 10, 12, 0);

    private final TransactionRepository repository = mock(TransactionRepository.class);
    private FinancialSummaryService service;
    private Category salary;
    private Category food;
    private Category rent;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        service = new FinancialSummaryService(repository, clock);
        salary = category(1L, "Salário", TransactionType.INCOME);
        food = category(8L, "Alimentação", TransactionType.EXPENSE);
        rent = category(9L, "Moradia", TransactionType.EXPENSE);
    }

    @Test
    void emptyHistoryYieldsZeroedSummaryWithFullMonthlySeries() {
        when(repository.findByUserIdOrderByDateTimeDescIdDesc(1L)).thenReturn(List.of());

        SummaryResponse summary = service.summarize(1L);

        assertThat(summary.balance()).isEqualByComparingTo("0");
        assertThat(summary.monthly()).hasSize(FinancialSummaryService.MONTHS_IN_TREND);
        assertThat(summary.monthly().get(0).month()).isEqualTo("2026-07");
        assertThat(summary.monthly().get(5).month()).isEqualTo("2026-12");
        assertThat(summary.expensesThisMonth()).isEmpty();
    }

    @Test
    void balanceIsIncomeMinusExpensesAcrossAllTime() {
        when(repository.findByUserIdOrderByDateTimeDescIdDesc(1L)).thenReturn(List.of(
                tx(salary, "5000.00", NOW.minusDays(1)),
                tx(food, "120.50", NOW.minusDays(2)),
                tx(rent, "1500.00", NOW.minusYears(2))));

        SummaryResponse summary = service.summarize(1L);

        assertThat(summary.totalIncome()).isEqualByComparingTo("5000.00");
        assertThat(summary.totalExpense()).isEqualByComparingTo("1620.50");
        assertThat(summary.balance()).isEqualByComparingTo("3379.50");
    }

    @Test
    void decimalAmountsAreSummedExactly() {
        when(repository.findByUserIdOrderByDateTimeDescIdDesc(1L)).thenReturn(List.of(
                tx(food, "0.10", NOW), tx(food, "0.20", NOW)));

        assertThat(service.summarize(1L).totalExpense()).isEqualTo(new BigDecimal("0.30"));
    }

    @Test
    void weekWindowStartsSevenDaysAgoAndIsInclusive() {
        when(repository.findByUserIdOrderByDateTimeDescIdDesc(1L)).thenReturn(List.of(
                tx(salary, "100.00", NOW.minusDays(7)),
                tx(salary, "999.00", NOW.minusDays(7).minusSeconds(1)),
                tx(food, "40.00", NOW.plusDays(3))));

        SummaryResponse summary = service.summarize(1L);

        assertThat(summary.weekIncome()).isEqualByComparingTo("100.00");
        assertThat(summary.weekExpense()).isEqualByComparingTo("40.00");
    }

    @Test
    void monthlySeriesAndCategoryBreakdownCoverTheRightMonths() {
        when(repository.findByUserIdOrderByDateTimeDescIdDesc(1L)).thenReturn(List.of(
                tx(salary, "3000.00", LocalDateTime.of(2026, 12, 5, 9, 0)),
                tx(food, "200.00", LocalDateTime.of(2026, 12, 6, 9, 0)),
                tx(food, "50.00", LocalDateTime.of(2026, 12, 7, 9, 0)),
                tx(rent, "900.00", LocalDateTime.of(2026, 12, 1, 9, 0)),
                tx(food, "70.00", LocalDateTime.of(2026, 11, 20, 9, 0)),
                tx(food, "10.00", LocalDateTime.of(2025, 1, 1, 9, 0))));

        SummaryResponse summary = service.summarize(1L);

        SummaryResponse.MonthlyTotal december = summary.monthly().get(5);
        assertThat(december.income()).isEqualByComparingTo("3000.00");
        assertThat(december.expense()).isEqualByComparingTo("1150.00");
        assertThat(summary.monthly().get(4).expense()).isEqualByComparingTo("70.00");

        assertThat(summary.expensesThisMonth()).extracting(SummaryResponse.CategoryTotal::categoryName)
                .containsExactly("Moradia", "Alimentação");
        assertThat(summary.expensesThisMonth().get(1).total()).isEqualByComparingTo("250.00");
    }

    private static Category category(Long id, String name, TransactionType type) {
        Category category = new Category(name, type);
        ReflectionTestUtils.setField(category, "id", id);
        return category;
    }

    private static Transaction tx(Category category, String amount, LocalDateTime when) {
        return new Transaction(null, category, "t", new BigDecimal(amount), when);
    }
}
