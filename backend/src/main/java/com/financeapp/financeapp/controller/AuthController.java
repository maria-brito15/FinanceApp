package com.financeapp.financeapp.controller;

import com.financeapp.financeapp.dto.ForgotPasswordRequest;
import com.financeapp.financeapp.dto.LoginRequest;
import com.financeapp.financeapp.dto.RegisterRequest;
import com.financeapp.financeapp.dto.ResetPasswordRequest;
import com.financeapp.financeapp.dto.TokenRequest;
import com.financeapp.financeapp.dto.UserResponse;
import com.financeapp.financeapp.models.User;
import com.financeapp.financeapp.security.AuthenticatedUser;
import com.financeapp.financeapp.security.SessionAuthenticator;
import com.financeapp.financeapp.security.SessionRevoker;
import com.financeapp.financeapp.service.AccountSecurityService;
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
 * Registration, login, "who am I", and the e-mail based recovery flows.
 *
 * <p>Logout ({@code POST /auth/logout}) is handled by Spring Security; see
 * {@link com.financeapp.financeapp.config.SecurityConfig}.
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserService userService;
    private final AccountSecurityService accountSecurity;
    private final SessionAuthenticator sessionAuthenticator;
    private final SessionRevoker sessionRevoker;

    public AuthController(UserService userService, AccountSecurityService accountSecurity,
                          SessionAuthenticator sessionAuthenticator, SessionRevoker sessionRevoker) {
        this.userService = userService;
        this.accountSecurity = accountSecurity;
        this.sessionAuthenticator = sessionAuthenticator;
        this.sessionRevoker = sessionRevoker;
    }

    /** Creates an account. Does not log the user in. */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return UserResponse.from(userService.register(request));
    }

    /**
     * Verifies credentials and starts a session. Repeated failures from the same client are answered
     * with {@code 429} and a {@code Retry-After} header.
     */
    @PostMapping("/login")
    public UserResponse login(@Valid @RequestBody LoginRequest request,
                              HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        User user = userService.login(request.email(), request.password(), httpRequest.getRemoteAddr());
        sessionAuthenticator.establish(user, httpRequest, httpResponse);
        return UserResponse.from(user);
    }

    /** Returns the account bound to the current session. */
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal AuthenticatedUser principal) {
        return UserResponse.from(userService.getById(principal.id()));
    }

    /** Sends a reset link if the address is registered. Always {@code 202}, to avoid revealing accounts. */
    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        accountSecurity.requestPasswordReset(request.email());
    }

    /** Sets a new password from a reset link and ends every session of that user. */
    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        Long userId = accountSecurity.resetPassword(request.token(), request.newPassword());
        sessionRevoker.revokeAll(userId, null);
    }

    /** Confirms an e-mail address from a verification link. */
    @PostMapping("/verify-email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verifyEmail(@Valid @RequestBody TokenRequest request) {
        accountSecurity.verifyEmail(request.token());
    }
}
