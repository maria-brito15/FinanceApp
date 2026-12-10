package com.financeapp.financeapp.dto;

import com.financeapp.financeapp.models.User;

/**
 * Public view of an account. Never contains the password hash.
 *
 * @param id account identifier
 * @param username display name
 * @param email e-mail address
 * @param emailVerified whether the e-mail address has been confirmed (always {@code true} when the
 *                      server has no mail configuration, since nothing can be verified)
 */
public record UserResponse(Long id, String username, String email, boolean emailVerified) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), user.isEmailVerified());
    }
}
