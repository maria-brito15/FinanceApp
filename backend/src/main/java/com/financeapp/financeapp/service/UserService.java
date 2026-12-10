package com.financeapp.financeapp.service;

import com.financeapp.financeapp.dto.RegisterRequest;
import com.financeapp.financeapp.dto.UserRequest;
import com.financeapp.financeapp.exception.DuplicateResourceException;
import com.financeapp.financeapp.exception.InvalidCredentialsException;
import com.financeapp.financeapp.exception.InvalidRequestException;
import com.financeapp.financeapp.exception.ResourceNotFoundException;
import com.financeapp.financeapp.models.User;
import com.financeapp.financeapp.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Account lifecycle: registration, credential verification and profile edits.
 *
 * <p>Owns the account rules (unique username, unique case-insensitive e-mail, hashed passwords)
 * so that controllers only translate HTTP.
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    /** Compared against when the e-mail is unknown so both failures cost the same time. */
    private final String decoyHash;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.decoyHash = passwordEncoder.encode("decoy-password-for-timing");
    }

    /**
     * Creates an account.
     *
     * @param request validated registration data
     * @return the persisted account
     * @throws DuplicateResourceException if the e-mail or username is already taken
     */
    @Transactional
    public User register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        String username = request.username().trim();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("E-mail já cadastrado.");
        }
        if (userRepository.existsByUsername(username)) {
            throw new DuplicateResourceException("Nome de usuário já cadastrado.");
        }
        return userRepository.save(new User(username, email, passwordEncoder.encode(request.password())));
    }

    /**
     * Verifies credentials.
     *
     * @param email e-mail (case-insensitive)
     * @param password clear-text password
     * @return the authenticated account
     * @throws InvalidCredentialsException if the e-mail is unknown or the password is wrong; the two
     *         cases are indistinguishable to the caller
     */
    @Transactional(readOnly = true)
    public User authenticate(String email, String password) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(email)).orElse(null);
        boolean matches = passwordEncoder.matches(password, user != null ? user.getPasswordHash() : decoyHash);
        if (user == null || !matches) {
            throw new InvalidCredentialsException();
        }
        return user;
    }

    /**
     * @param id account identifier
     * @return the account
     * @throws ResourceNotFoundException if it no longer exists
     */
    @Transactional(readOnly = true)
    public User getById(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));
    }

    /**
     * Applies a partial profile update.
     *
     * @param id account to change
     * @param request new values; {@code null} fields are left untouched
     * @return the updated account
     * @throws InvalidRequestException if a supplied value is blank
     * @throws DuplicateResourceException if the new e-mail or username belongs to another account
     */
    @Transactional
    public User updateProfile(Long id, UserRequest request) {
        User user = getById(id);
        if (request.username() != null) {
            String username = request.username().trim();
            if (username.isEmpty()) {
                throw new InvalidRequestException("O nome de usuário não pode ficar vazio.");
            }
            if (userRepository.existsByUsernameAndIdNot(username, id)) {
                throw new DuplicateResourceException("Nome de usuário já cadastrado.");
            }
            user.setUsername(username);
        }
        if (request.email() != null) {
            String email = normalizeEmail(request.email());
            if (email.isEmpty()) {
                throw new InvalidRequestException("O e-mail não pode ficar vazio.");
            }
            if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
                throw new DuplicateResourceException("E-mail já cadastrado.");
            }
            user.setEmail(email);
        }
        return user;
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
