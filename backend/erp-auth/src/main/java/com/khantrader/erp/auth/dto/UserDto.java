package com.khantrader.erp.auth.dto;

import lombok.Builder;

import java.time.Instant;
import java.util.Set;

/**
 * Data transfer object for user profile information returned by the API.
 *
 * <p>Used for user listing, profile retrieval ({@code GET /api/v1/auth/me}),
 * and user management endpoints. Does not include the password hash.</p>
 */
@Builder
public record UserDto(

        /**
         * The user's unique identifier.
         */
        Long id,

        /**
         * The user's unique login username.
         */
        String username,

        /**
         * The user's email address.
         */
        String email,

        /**
         * The user's display name.
         */
        String fullName,

        /**
         * The ID of the company this user belongs to.
         */
        Long companyId,

        /**
         * The name of the company this user belongs to.
         */
        String companyName,

        /**
         * Whether the user account is enabled.
         */
        boolean enabled,

        /**
         * Whether the account is currently locked due to failed login attempts.
         */
        boolean accountLocked,

        /**
         * The set of role names assigned to the user.
         */
        Set<String> roles,

        /**
         * The complete set of permissions granted to the user via their roles.
         */
        Set<String> permissions,

        /**
         * Timestamp of the user's most recent successful login.
         */
        Instant lastLogin,

        /**
         * Timestamp when the user record was created.
         */
        Instant createdAt

) {}
