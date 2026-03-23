package com.khantrader.erp.auth.dto;

import lombok.Builder;

import java.util.Set;

/**
 * Response record returned after a successful authentication request.
 *
 * <p>Contains the access token (short-lived JWT), refresh token (longer-lived JWT
 * for obtaining new access tokens), token expiry in seconds, and the authenticated
 * user's profile and authorities.</p>
 */
@Builder
public record LoginResponse(

        /**
         * The JWT access token. Must be sent as {@code Authorization: Bearer <token>}
         * on all protected API requests.
         */
        String token,

        /**
         * The JWT refresh token used to obtain a new access token when the current one expires.
         * Valid for 7 days. Submit to {@code POST /api/v1/auth/refresh}.
         */
        String refreshToken,

        /**
         * Access token lifetime in seconds. Clients should refresh the token before expiry.
         */
        Long expiresIn,

        /**
         * Basic user profile information included for UI display purposes.
         */
        UserInfo user

) {

    /**
     * Nested record carrying the authenticated user's profile and authority information.
     */
    @Builder
    public record UserInfo(

            /**
             * The user's unique identifier.
             */
            Long id,

            /**
             * The user's login username.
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
             * The set of role names assigned to the user (e.g., {@code "ROLE_ADMIN"}).
             */
            Set<String> roles,

            /**
             * The complete set of permission names granted to the user via their roles
             * (e.g., {@code "GL_JOURNAL_POST"}, {@code "AP_INVOICE_CREATE"}).
             */
            Set<String> permissions

    ) {}
}
