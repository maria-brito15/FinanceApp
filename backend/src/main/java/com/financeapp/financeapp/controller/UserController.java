package com.financeapp.financeapp.controller;

import com.financeapp.financeapp.dto.UserRequest;
import com.financeapp.financeapp.dto.UserResponse;
import com.financeapp.financeapp.security.AuthenticatedUser;
import com.financeapp.financeapp.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Profile management for the logged-in user. */
@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /** Updates the caller's username and/or e-mail. Omitted fields are unchanged. */
    @PostMapping("/edit")
    public UserResponse editProfile(@AuthenticationPrincipal AuthenticatedUser principal,
                                    @Valid @RequestBody UserRequest request) {
        return UserResponse.from(userService.updateProfile(principal.id(), request));
    }
}
