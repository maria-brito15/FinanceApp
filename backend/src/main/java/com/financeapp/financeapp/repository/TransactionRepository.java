package com.financeapp.financeapp.repository;

import com.financeapp.financeapp.models.Transaction;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Persistence for {@link Transaction}. Every query is scoped by owner so that a user can never
 * read or change another user's data, even by guessing identifiers.
 */
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    /** Newest first; categories are fetched in the same query to avoid one lookup per row. */
    @EntityGraph(attributePaths = "category")
    List<Transaction> findByUserIdOrderByDateTimeDescIdDesc(Long userId);

    @EntityGraph(attributePaths = "category")
    Optional<Transaction> findByIdAndUserId(Long id, Long userId);

    /** @return the number of deleted rows: {@code 1} if the user owned the transaction, else {@code 0} */
    @Modifying
    @Query("delete from Transaction t where t.id = :id and t.user.id = :userId")
    int deleteByIdAndUserId(@Param("id") Long id, @Param("userId") Long userId);
}
