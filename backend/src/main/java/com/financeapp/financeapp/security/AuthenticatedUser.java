package com.financeapp.financeapp.security;

import java.io.Serializable;
import java.security.Principal;

/**
 * The principal stored in the session after a successful login.
 *
 * <p>Holds only the account id: controllers receive it through
 * {@code @AuthenticationPrincipal} and use it to scope every data access to the caller.
 * Implementing {@link Principal} makes the id the session's principal name, which is how
 * {@link SessionRevoker} finds all sessions of one user.
 *
 * @param id identifier of the logged-in {@link com.financeapp.financeapp.models.User}
 */
public record AuthenticatedUser(Long id) implements Serializable, Principal {

    @Override
    public String getName() {
        return String.valueOf(id);
    }
}
