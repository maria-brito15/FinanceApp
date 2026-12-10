package com.financeapp.financeapp.dto;

import com.financeapp.financeapp.models.User;

/**
 * Public view of an account. Never contains the password hash.
 *
 * @param id account identifier
 * @param username display name
 * @param email e-mail address
 */
public record UserResponse(Long id, String username, String email) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail());
    }
}
