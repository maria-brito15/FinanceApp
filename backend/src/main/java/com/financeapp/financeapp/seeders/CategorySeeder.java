package com.financeapp.financeapp.seeders;

import com.financeapp.financeapp.models.Category;
import com.financeapp.financeapp.models.TransactionType;
import com.financeapp.financeapp.repository.CategoryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seeds the shared category list on first start-up.
 *
 * <p>Runs only when the {@code categories} table is empty, so it never duplicates or overwrites
 * existing data. Order matters: it fixes the identifiers (1-7 income, 8-17 expenses) that older
 * clients hard-coded.
 */
@Component
public class CategorySeeder implements CommandLineRunner {

    private final CategoryRepository categoryRepository;

    public CategorySeeder(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Override
    public void run(String... args) {
        if (categoryRepository.count() > 0) {
            return;
        }
        categoryRepository.saveAll(List.of(
                new Category("Salário", TransactionType.INCOME),
                new Category("Bônus", TransactionType.INCOME),
                new Category("Renda Extra", TransactionType.INCOME),
                new Category("Investimentos", TransactionType.INCOME),
                new Category("Venda de Produto", TransactionType.INCOME),
                new Category("Reembolso", TransactionType.INCOME),
                new Category("Presentes", TransactionType.INCOME),

                new Category("Alimentação", TransactionType.EXPENSE),
                new Category("Moradia", TransactionType.EXPENSE),
                new Category("Transporte", TransactionType.EXPENSE),
                new Category("Saúde", TransactionType.EXPENSE),
                new Category("Lazer", TransactionType.EXPENSE),
                new Category("Educação", TransactionType.EXPENSE),
                new Category("Contas", TransactionType.EXPENSE),
                new Category("Vestuário", TransactionType.EXPENSE),
                new Category("Impostos e Taxas", TransactionType.EXPENSE),
                new Category("Empréstimos e Financiamentos", TransactionType.EXPENSE)));
    }
}
