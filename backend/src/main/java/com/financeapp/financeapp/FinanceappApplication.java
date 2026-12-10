package com.financeapp.financeapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/**
 * Entry point of the FinanceApp REST API.
 *
 * <p>{@link UserDetailsServiceAutoConfiguration} is excluded: accounts live in the database and are
 * verified by {@code UserService}, so Spring Boot's default in-memory user with a random password
 * would only be an unused credential.
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class FinanceappApplication {

    public static void main(String[] args) {
        SpringApplication.run(FinanceappApplication.class, args);
    }
}
