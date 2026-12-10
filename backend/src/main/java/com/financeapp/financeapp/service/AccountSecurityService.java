package com.financeapp.financeapp.service;

import com.financeapp.financeapp.exception.InvalidRequestException;
import com.financeapp.financeapp.exception.ResourceNotFoundException;
import com.financeapp.financeapp.models.AuthToken.Purpose;
import com.financeapp.financeapp.models.User;
import com.financeapp.financeapp.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.util.Locale;

/**
 * Credential lifecycle beyond login: password change, password reset and e-mail verification.
 *
 * <p>Session revocation after a credential change is an HTTP-session concern and is performed by
 * the controllers through {@link com.financeapp.financeapp.security.SessionRevoker}.
 */
@Service
public class AccountSecurityService {

    private static final Duration VERIFICATION_LIFETIME = Duration.ofHours(24);
    private static final Duration RESET_LIFETIME = Duration.ofHours(1);

    private final UserRepository userRepository;
    private final AuthTokenService tokens;
    private final MailService mail;
    private final PasswordEncoder passwordEncoder;

    public AccountSecurityService(UserRepository userRepository, AuthTokenService tokens, MailService mail,
                                  PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.tokens = tokens;
        this.mail = mail;
        this.passwordEncoder = passwordEncoder;
    }

    /** @return whether e-mail based flows (verification, reset) are available */
    public boolean isMailEnabled() {
        return mail.isEnabled();
    }

    /**
     * Sends a verification e-mail once the surrounding transaction has committed. No-op when
     * e-mail is not configured.
     */
    public void sendVerification(User user) {
        if (!mail.isEnabled()) {
            return;
        }
        String token = tokens.issue(user, Purpose.EMAIL_VERIFICATION, VERIFICATION_LIFETIME);
        afterCommit(() -> mail.sendVerification(user, token));
    }

    /**
     * Changes the password of a logged-in user.
     *
     * @throws InvalidRequestException if {@code currentPassword} is wrong
     */
    @Transactional
    public void changePassword(Long userId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new InvalidRequestException("Senha atual incorreta.");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
    }

    /**
     * Starts a password reset. Always completes silently so callers cannot learn which e-mail
     * addresses are registered; nothing is sent when e-mail is not configured.
     */
    @Transactional
    public void requestPasswordReset(String email) {
        if (!mail.isEnabled()) {
            return;
        }
        userRepository.findByEmailIgnoreCase(email.trim().toLowerCase(Locale.ROOT)).ifPresent(user -> {
            String token = tokens.issue(user, Purpose.PASSWORD_RESET, RESET_LIFETIME);
            afterCommit(() -> mail.sendPasswordReset(user, token));
        });
    }

    /**
     * Completes a password reset.
     *
     * @return the id of the user whose password changed (so the caller can revoke their sessions)
     * @throws InvalidRequestException if the token is invalid or expired
     */
    @Transactional
    public Long resetPassword(String token, String newPassword) {
        User user = tokens.consume(token, Purpose.PASSWORD_RESET);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        return user.getId();
    }

    /** Confirms ownership of an e-mail address. */
    @Transactional
    public void verifyEmail(String token) {
        tokens.consume(token, Purpose.EMAIL_VERIFICATION).setEmailVerified(true);
    }

    /** Re-sends the verification e-mail to an unverified user. */
    @Transactional
    public void resendVerification(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));
        if (!user.isEmailVerified()) {
            sendVerification(user);
        }
    }

    private static void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
