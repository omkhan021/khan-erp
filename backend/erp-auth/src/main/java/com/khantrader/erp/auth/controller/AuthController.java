package com.khantrader.erp.auth.controller;

import com.khantrader.erp.auth.dto.*;
import com.khantrader.erp.auth.service.AuthService;
import com.khantrader.erp.core.dto.ApiResponse;
import com.khantrader.erp.core.exception.ErpException;
import com.khantrader.erp.core.exception.ErrorCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller providing authentication and user management endpoints.
 *
 * <p>All auth endpoints are public (no JWT required) except {@code /me},
 * {@code /logout}, and {@code /change-password} which require a valid access token.
 * User creation requires the {@code ROLE_ADMIN} authority.</p>
 *
 * <p>Base path: {@code /api/v1/auth}</p>
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Authentication and user management endpoints")
public class AuthController {

    private final AuthService authService;

    /**
     * Authenticates a user with username and password, returning JWT tokens.
     *
     * <p>POST {@code /api/v1/auth/login}</p>
     *
     * @param request the login credentials
     * @return HTTP 200 with access token, refresh token, expiry, and user info
     */
    @PostMapping("/login")
    @Operation(summary = "Login", description = "Authenticate with username and password to receive JWT tokens")
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest request) {

        LoginResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success("Login successful", response));
    }

    /**
     * Issues a new access token using a valid refresh token.
     *
     * <p>POST {@code /api/v1/auth/refresh}</p>
     *
     * @param refreshToken the refresh token value from the {@code Authorization: Bearer} header
     * @return HTTP 200 with new access and refresh tokens
     */
    @PostMapping("/refresh")
    @Operation(summary = "Refresh Token", description = "Obtain a new access token using a valid refresh token")
    public ResponseEntity<ApiResponse<LoginResponse>> refresh(
            @RequestHeader("Authorization") String authHeader) {

        String refreshToken = extractBearerToken(authHeader);
        LoginResponse response = authService.refreshToken(refreshToken);
        return ResponseEntity.ok(ApiResponse.success("Token refreshed successfully", response));
    }

    /**
     * Logs out the current user by blacklisting their access token.
     *
     * <p>POST {@code /api/v1/auth/logout}</p>
     *
     * @param authHeader the {@code Authorization: Bearer <token>} header
     * @return HTTP 200 with a success message
     */
    @PostMapping("/logout")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Logout", description = "Invalidate the current access token")
    public ResponseEntity<ApiResponse<Void>> logout(
            @RequestHeader("Authorization") String authHeader) {

        String token = extractBearerToken(authHeader);
        authService.logout(token);
        return ResponseEntity.ok(ApiResponse.success("Logged out successfully"));
    }

    /**
     * Returns the profile and permissions of the currently authenticated user.
     *
     * <p>GET {@code /api/v1/auth/me}</p>
     *
     * @return HTTP 200 with the current user's {@link UserDto}
     */
    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Current User", description = "Get the currently authenticated user's profile")
    public ResponseEntity<ApiResponse<UserDto>> getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        UserDto dto = authService.getCurrentUserDto(auth.getName());
        return ResponseEntity.ok(ApiResponse.success("User profile retrieved", dto));
    }

    /**
     * Changes the password for the currently authenticated user.
     *
     * <p>POST {@code /api/v1/auth/change-password}</p>
     *
     * @param request the password change request
     * @return HTTP 200 with a success message
     */
    @PostMapping("/change-password")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Change Password", description = "Change the current user's password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request) {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        authService.changePassword(request, auth.getName());
        return ResponseEntity.ok(ApiResponse.success("Password changed successfully"));
    }

    /**
     * Creates a new ERP user account. Requires {@code ROLE_ADMIN}.
     *
     * <p>POST {@code /api/v1/auth/users}</p>
     *
     * @param request the user creation request
     * @return HTTP 201 with the created user's {@link UserDto}
     */
    @PostMapping("/users")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Create User", description = "Create a new ERP user account (Admin only)")
    public ResponseEntity<ApiResponse<UserDto>> createUser(
            @Valid @RequestBody CreateUserRequest request) {

        UserDto created = authService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("User created successfully", created));
    }

    /**
     * Extracts the token string from a {@code Authorization: Bearer <token>} header.
     *
     * @param authHeader the full Authorization header value
     * @return the token string
     * @throws ErpException if the header is missing or not in Bearer format
     */
    private String extractBearerToken(String authHeader) {
        if (!StringUtils.hasText(authHeader) || !authHeader.startsWith("Bearer ")) {
            throw new ErpException(ErrorCode.TOKEN_INVALID,
                    "Authorization header must be in format: Bearer <token>");
        }
        return authHeader.substring(7).trim();
    }
}
