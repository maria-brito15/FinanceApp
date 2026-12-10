package com.financeapp.financeapp.security;

import com.financeapp.financeapp.models.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Turns a verified {@link User} into an authenticated HTTP session.
 *
 * <p>Credential checking stays in {@link com.financeapp.financeapp.service.UserService}; this class
 * only establishes the session, so the login endpoint remains a thin JSON API instead of a form
 * login. The browser receives nothing but the opaque, {@code HttpOnly} session cookie.
 */
@Component
public class SessionAuthenticator {

    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    /**
     * Stores an authenticated context in the session.
     *
     * <p>If the client already holds a session its id is rotated first (session-fixation defence).
     *
     * @param user the account that just proved its identity
     * @param request current request
     * @param response current response, used to write the session cookie
     */
    public void establish(User user, HttpServletRequest request, HttpServletResponse response) {
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                new AuthenticatedUser(user.getId()), null, List.of()));
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
    }
}
