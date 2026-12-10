package com.financeapp.financeapp.controller;

import com.financeapp.financeapp.dto.ChangePasswordRequest;
import com.financeapp.financeapp.dto.UserRequest;
import com.financeapp.financeapp.dto.UserResponse;
import com.financeapp.financeapp.security.AuthenticatedUser;
import com.financeapp.financeapp.security.SessionRevoker;
import com.financeapp.financeapp.service.AccountSecurityService;
import com.financeapp.financeapp.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Profile and credential management for the logged-in user. */
@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;
    private final AccountSecurityService accountSecurity;
    private final SessionRevoker sessionRevoker;

    public UserController(UserService userService, AccountSecurityService accountSecurity,
                          SessionRevoker sessionRevoker) {
        this.userService = userService;
        this.accountSecurity = accountSecurity;
        this.sessionRevoker = sessionRevoker;
    }

    /** Updates the caller's username and/or e-mail. Omitted fields are unchanged. */
    @PostMapping("/edit")
    public UserResponse editProfile(@AuthenticationPrincipal AuthenticatedUser principal,
                                    @Valid @RequestBody UserRequest request) {
        return UserResponse.from(userService.updateProfile(principal.id(), request));
    }

    /**
     * Changes the password after checking the current one. Every <em>other</em> session of the user
     * is ended; the caller stays logged in.
     */
    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal AuthenticatedUser principal,
                               @Valid @RequestBody ChangePasswordRequest request, HttpServletRequest http) {
        accountSecurity.changePassword(principal.id(), request.currentPassword(), request.newPassword());
        HttpSession session = http.getSession(false);
        sessionRevoker.revokeAll(principal.id(), session != null ? session.getId() : null);
    }

    /** Re-sends the verification e-mail (no-op if already verified or mail is not configured). */
    @PostMapping("/resend-verification")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void resendVerification(@AuthenticationPrincipal AuthenticatedUser principal) {
        accountSecurity.resendVerification(principal.id());
    }
}
