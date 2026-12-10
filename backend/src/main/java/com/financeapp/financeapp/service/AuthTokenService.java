package com.financeapp.financeapp.service;

import com.financeapp.financeapp.exception.InvalidRequestException;
import com.financeapp.financeapp.models.AuthToken;
import com.financeapp.financeapp.models.AuthToken.Purpose;
import com.financeapp.financeapp.models.User;
import com.financeapp.financeapp.repository.AuthTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Creates and redeems the single-use secrets behind e-mail verification and password reset.
 *
 * <p>The secret is 256 random bits, handed out once and stored only as a SHA-256 hash.
 */
@Service
public class AuthTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final AuthTokenRepository repository;
    private final Clock clock;

    public AuthTokenService(AuthTokenRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /**
     * Issues a new token and invalidates the user's earlier open tokens of the same purpose.
     *
     * @return the raw secret to put in the e-mail link; it cannot be recovered later
     */
    @Transactional
    public String issue(User user, Purpose purpose, Duration lifetime) {
        LocalDateTime now = LocalDateTime.now(clock);
        repository.invalidateOpenTokens(user.getId(), purpose, now);
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        repository.save(new AuthToken(user, purpose, hash(raw), now, now.plus(lifetime)));
        return raw;
    }

    /**
     * Redeems a token exactly once.
     *
     * @return the user the token was issued to
     * @throws InvalidRequestException if the token is unknown, expired, already used or for another purpose
     */
    @Transactional
    public User consume(String raw, Purpose purpose) {
        LocalDateTime now = LocalDateTime.now(clock);
        AuthToken token = repository.findByTokenHash(hash(raw == null ? "" : raw))
                .filter(t -> t.getPurpose() == purpose && t.getUsedAt() == null && t.getExpiresAt().isAfter(now))
                .orElseThrow(() -> new InvalidRequestException("Link inválido ou expirado."));
        token.markUsed(now);
        return token.getUser();
    }

    static String hash(String raw) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is always available", e);
        }
    }
}
