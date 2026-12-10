package com.financeapp.financeapp.repository;

import com.financeapp.financeapp.models.AuthToken;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface AuthTokenRepository extends JpaRepository<AuthToken, Long> {

    @EntityGraph(attributePaths = "user")
    Optional<AuthToken> findByTokenHash(String tokenHash);

    /** Invalidates every still-unused token of a user for a purpose (a new one replaces them). */
    @Modifying
    @Query("update AuthToken t set t.usedAt = :now where t.user.id = :userId and t.purpose = :purpose and t.usedAt is null")
    int invalidateOpenTokens(@Param("userId") Long userId, @Param("purpose") AuthToken.Purpose purpose,
                             @Param("now") LocalDateTime now);
}
