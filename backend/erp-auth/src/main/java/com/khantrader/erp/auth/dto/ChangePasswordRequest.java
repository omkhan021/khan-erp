package com.khantrader.erp.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request record for changing an authenticated user's password.
 *
 * <p>Submitted to {@code POST /api/v1/auth/change-password}. The current password
 * is verified before the new password is set, preventing unauthorised password changes
 * even if a session is somehow hijacked.</p>
 */
public record ChangePasswordRequest(

        /**
         * The user's current password for verification. Must match the stored BCrypt hash.
         */
        @NotBlank(message = "Current password is required")
        String currentPassword,

        /**
         * The desired new password. Must meet complexity requirements.
         */
        @NotBlank(message = "New password is required")
        @Size(min = 8, max = 100, message = "New password must be between 8 and 100 characters")
        @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$",
                message = "Password must contain at least one uppercase letter, one lowercase letter, and one digit")
        String newPassword,

        /**
         * Confirmation of the new password. Must match {@code newPassword} exactly.
         * Validated at the service layer, not at the bean-validation layer.
         */
        @NotBlank(message = "Password confirmation is required")
        String confirmPassword

) {}
