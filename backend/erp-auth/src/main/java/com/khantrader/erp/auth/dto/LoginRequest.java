package com.khantrader.erp.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request record for user authentication via username and password.
 *
 * <p>Submitted to {@code POST /api/v1/auth/login}. On successful authentication,
 * the server responds with a {@link LoginResponse} containing JWT tokens.</p>
 */
public record LoginRequest(

        /**
         * The user's login username. Must not be blank.
         */
        @NotBlank(message = "Username is required")
        @Size(max = 50, message = "Username must not exceed 50 characters")
        String username,

        /**
         * The user's plain-text password. Must not be blank.
         * Never logged or stored; only used to verify against the stored BCrypt hash.
         */
        @NotBlank(message = "Password is required")
        @Size(min = 1, max = 100, message = "Password must not exceed 100 characters")
        String password

) {}
