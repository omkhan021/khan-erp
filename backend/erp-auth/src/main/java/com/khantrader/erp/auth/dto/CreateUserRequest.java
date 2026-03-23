package com.khantrader.erp.auth.dto;

import jakarta.validation.constraints.*;

import java.util.Set;

/**
 * Request record for creating a new ERP user account.
 *
 * <p>Submitted to {@code POST /api/v1/auth/users} by administrators.
 * The password is hashed server-side using BCrypt before storage.</p>
 */
public record CreateUserRequest(

        /**
         * Desired login username. Must be unique across the system.
         */
        @NotBlank(message = "Username is required")
        @Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters")
        @Pattern(regexp = "^[a-zA-Z0-9._-]+$",
                message = "Username may only contain letters, digits, dots, underscores, and hyphens")
        String username,

        /**
         * User's email address. Must be unique across the system.
         */
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be a valid email address")
        @Size(max = 100, message = "Email must not exceed 100 characters")
        String email,

        /**
         * Initial password for the account. Will be BCrypt-hashed before storage.
         * Minimum 8 characters; must contain at least one uppercase, one lowercase, one digit.
         */
        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
        @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$",
                message = "Password must contain at least one uppercase letter, one lowercase letter, and one digit")
        String password,

        /**
         * Full display name of the user.
         */
        @NotBlank(message = "Full name is required")
        @Size(max = 100, message = "Full name must not exceed 100 characters")
        String fullName,

        /**
         * ID of the company this user belongs to.
         */
        @NotNull(message = "Company ID is required")
        Long companyId,

        /**
         * Set of role names to assign to the new user (e.g., {@code "ROLE_GL_USER"}).
         * If empty, the user will have no module access.
         */
        Set<String> roleNames

) {}
