package com.financeapp.financeapp.service;

import com.financeapp.financeapp.dto.TransactionRequest;
import com.financeapp.financeapp.dto.TransactionResponse;
import com.financeapp.financeapp.exception.InvalidRequestException;
import com.financeapp.financeapp.exception.ResourceNotFoundException;
import com.financeapp.financeapp.models.Category;
import com.financeapp.financeapp.models.Transaction;
import com.financeapp.financeapp.repository.CategoryRepository;
import com.financeapp.financeapp.repository.TransactionRepository;
import com.financeapp.financeapp.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * CRUD operations on a user's transactions.
 *
 * <p>Every method takes the owner's id explicitly and scopes all access to it: a transaction that
 * belongs to somebody else is reported as not found, never as forbidden, so identifiers cannot be
 * probed.
 */
@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final Clock clock;

    public TransactionService(TransactionRepository transactionRepository, UserRepository userRepository,
                              CategoryRepository categoryRepository, Clock clock) {
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.clock = clock;
    }

    /**
     * @param userId owner
     * @return the owner's transactions, newest first
     */
    @Transactional(readOnly = true)
    public List<TransactionResponse> list(Long userId) {
        return transactionRepository.findByUserIdOrderByDateTimeDescIdDesc(userId).stream()
                .map(TransactionResponse::from)
                .toList();
    }

    /**
     * Records a new transaction for the owner.
     *
     * @param userId owner, taken from the authenticated session
     * @param request validated payload; a missing {@code dateTime} defaults to the current moment
     * @return the stored transaction
     * @throws InvalidRequestException if the category does not exist
     */
    @Transactional
    public TransactionResponse create(Long userId, TransactionRequest request) {
        Category category = requireCategory(request.categoryId());
        LocalDateTime when = request.dateTime() != null ? request.dateTime() : LocalDateTime.now(clock);
        Transaction saved = transactionRepository.save(new Transaction(
                userRepository.getReferenceById(userId), category, request.title().trim(), request.amount(), when));
        return TransactionResponse.from(saved);
    }

    /**
     * Replaces the editable fields of an existing transaction.
     *
     * @param userId owner, taken from the authenticated session
     * @param id transaction to change
     * @param request validated payload; a missing {@code dateTime} keeps the current value
     * @return the stored transaction
     * @throws ResourceNotFoundException if the transaction does not exist or belongs to someone else
     * @throws InvalidRequestException if the category does not exist
     */
    @Transactional
    public TransactionResponse update(Long userId, Long id, TransactionRequest request) {
        Transaction transaction = requireOwned(userId, id);
        transaction.setCategory(requireCategory(request.categoryId()));
        transaction.setTitle(request.title().trim());
        transaction.setAmount(request.amount());
        if (request.dateTime() != null) {
            transaction.setDateTime(request.dateTime());
        }
        return TransactionResponse.from(transaction);
    }

    /**
     * @param userId owner, taken from the authenticated session
     * @param id transaction to remove
     * @throws ResourceNotFoundException if the transaction does not exist or belongs to someone else
     */
    @Transactional
    public void delete(Long userId, Long id) {
        if (transactionRepository.deleteByIdAndUserId(id, userId) == 0) {
            throw new ResourceNotFoundException("Transação não encontrada.");
        }
    }

    private Transaction requireOwned(Long userId, Long id) {
        return transactionRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Transação não encontrada."));
    }

    private Category requireCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new InvalidRequestException("Categoria não encontrada."));
    }
}
