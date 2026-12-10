package com.financeapp.financeapp.controller;

import com.financeapp.financeapp.dto.SummaryResponse;
import com.financeapp.financeapp.dto.TransactionRequest;
import com.financeapp.financeapp.dto.TransactionResponse;
import com.financeapp.financeapp.security.AuthenticatedUser;
import com.financeapp.financeapp.service.FinancialSummaryService;
import com.financeapp.financeapp.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Transaction endpoints. All operations act on the authenticated user's data only; the owner is
 * never read from the request.
 */
@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;
    private final FinancialSummaryService summaryService;

    public TransactionController(TransactionService transactionService, FinancialSummaryService summaryService) {
        this.transactionService = transactionService;
        this.summaryService = summaryService;
    }

    /** Lists the caller's transactions, newest first. */
    @GetMapping
    public List<TransactionResponse> list(@AuthenticationPrincipal AuthenticatedUser principal) {
        return transactionService.list(principal.id());
    }

    /** Dashboard figures: balance, weekly totals, monthly trend and expenses by category. */
    @GetMapping("/summary")
    public SummaryResponse summary(@AuthenticationPrincipal AuthenticatedUser principal) {
        return summaryService.summarize(principal.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse create(@AuthenticationPrincipal AuthenticatedUser principal,
                                      @Valid @RequestBody TransactionRequest request) {
        return transactionService.create(principal.id(), request);
    }

    @PutMapping("/{id}")
    public TransactionResponse update(@AuthenticationPrincipal AuthenticatedUser principal,
                                      @PathVariable Long id, @Valid @RequestBody TransactionRequest request) {
        return transactionService.update(principal.id(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthenticatedUser principal, @PathVariable Long id) {
        transactionService.delete(principal.id(), id);
    }
}
