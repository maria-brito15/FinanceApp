package com.financeapp.financeapp.security;

import java.io.Serializable;

/**
 * The principal stored in the server-side session after a successful login.
 *
 * <p>Holds only the account id: controllers receive it through
 * {@code @AuthenticationPrincipal} and use it to scope every data access to the caller.
 *
 * @param id identifier of the logged-in {@link com.financeapp.financeapp.models.User}
 */
public record AuthenticatedUser(Long id) implements Serializable {
}
