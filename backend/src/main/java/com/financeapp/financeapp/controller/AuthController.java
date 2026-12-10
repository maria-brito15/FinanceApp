package com.financeapp.financeapp.controller;

import com.financeapp.financeapp.dto.LoginRequest;
import com.financeapp.financeapp.dto.RegisterRequest;
import com.financeapp.financeapp.dto.UserResponse;
import com.financeapp.financeapp.models.User;
import com.financeapp.financeapp.security.AuthenticatedUser;
import com.financeapp.financeapp.security.SessionAuthenticator;
import com.financeapp.financeapp.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Registration, login and "who am I" endpoints.
 *
 * <p>Logout ({@code POST /auth/logout}) is handled by Spring Security; see
 * {@link com.financeapp.financeapp.config.SecurityConfig}.
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserService userService;
    private final SessionAuthenticator sessionAuthenticator;

    public AuthController(UserService userService, SessionAuthenticator sessionAuthenticator) {
        this.userService = userService;
        this.sessionAuthenticator = sessionAuthenticator;
    }

    /** Creates an account. Does not log the user in. */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return UserResponse.from(userService.register(request));
    }

    /** Verifies credentials and starts a session (the {@code JSESSIONID} cookie is set on the response). */
    @PostMapping("/login")
    public UserResponse login(@Valid @RequestBody LoginRequest request,
                              HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        User user = userService.authenticate(request.email(), request.password());
        sessionAuthenticator.establish(user, httpRequest, httpResponse);
        return UserResponse.from(user);
    }

    /** Returns the account bound to the current session. */
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal AuthenticatedUser principal) {
        return UserResponse.from(userService.getById(principal.id()));
    }
}
