package com.khantrader.erp.auth.service;

import com.khantrader.erp.auth.dto.*;
import com.khantrader.erp.auth.entity.RoleEntity;
import com.khantrader.erp.auth.entity.UserEntity;
import com.khantrader.erp.auth.repository.RoleRepository;
import com.khantrader.erp.auth.repository.UserRepository;
import com.khantrader.erp.core.entity.CompanyEntity;
import com.khantrader.erp.core.exception.*;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Core authentication and user management service for the Khan Trader ERP system.
 *
 * <p>Handles the complete authentication lifecycle: login, token refresh, logout,
 * password changes, and user creation. JWT token issuance is delegated to
 * {@link JwtService}. Spring Security authentication is performed via the injected
 * {@link AuthenticationManager}.</p>
 *
 * <p>Token blacklisting for logout uses an in-memory Caffeine cache named
 * {@code "tokenBlacklist"} with a TTL that matches the access token expiration.
 * This is suitable for single-instance deployments; a distributed cache (Redis)
 * should replace this for multi-instance production setups.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    /** Maximum failed login attempts before an account is automatically locked. */
    private static final int MAX_FAILED_ATTEMPTS = 5;

    /** Cache name used for the token blacklist. */
    private static final String TOKEN_BLACKLIST_CACHE = "tokenBlacklist";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final JwtService jwtService;
    private final UserDetailsServiceImpl userDetailsService;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final CacheManager cacheManager;
    private final EntityManager entityManager;

    @Value("${jwt.expiration:86400}")
    private long accessTokenExpirationSeconds;

    /**
     * Authenticates a user and issues a JWT access token and refresh token.
     *
     * <p>On successful authentication:</p>
     * <ol>
     *   <li>The failed attempt counter is reset to zero.</li>
     *   <li>The last login timestamp is updated.</li>
     *   <li>JWT access and refresh tokens are generated and returned.</li>
     * </ol>
     *
     * <p>On failed authentication:</p>
     * <ol>
     *   <li>The failed attempt counter is incremented.</li>
     *   <li>If the counter reaches {@code MAX_FAILED_ATTEMPTS}, the account is locked.</li>
     * </ol>
     *
     * @param request the login credentials
     * @return a {@link LoginResponse} with tokens and user info
     * @throws BadCredentialsException if the credentials are invalid
     * @throws LockedException         if the account has been locked
     */
    @Transactional
    public LoginResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.username(), request.password())
            );
        } catch (BadCredentialsException e) {
            handleFailedAttempt(request.username());
            throw e;
        }

        UserEntity user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new EntityNotFoundException("User", "username", request.username()));

        // Reset failed attempts and record login time
        userRepository.resetFailedAttemptsAndUpdateLastLogin(request.username(), Instant.now());

        UserDetails userDetails = userDetailsService.loadUserByUsername(request.username());
        String accessToken = jwtService.generateToken(userDetails);
        String refreshToken = jwtService.generateRefreshToken(userDetails);

        log.info("User '{}' logged in successfully", request.username());

        return buildLoginResponse(user, accessToken, refreshToken);
    }

    /**
     * Issues a new access token using a valid refresh token.
     *
     * <p>The refresh token is validated, the username extracted, the user reloaded
     * from the database (to pick up any permission changes), and new tokens issued.</p>
     *
     * @param refreshToken the refresh token string
     * @return a new {@link LoginResponse} with fresh tokens
     * @throws ErpException with {@link ErrorCode#TOKEN_INVALID} if the token is not a
     *                      valid refresh token or has been blacklisted
     */
    @Transactional(readOnly = true)
    public LoginResponse refreshToken(String refreshToken) {
        if (isTokenBlacklisted(refreshToken)) {
            throw new ErpException(ErrorCode.TOKEN_INVALID, "Refresh token has been revoked");
        }

        String username = jwtService.extractUsername(refreshToken);
        UserDetails userDetails = userDetailsService.loadUserByUsername(username);

        if (!jwtService.validateToken(refreshToken, userDetails)) {
            throw new ErpException(ErrorCode.TOKEN_INVALID, "Invalid or expired refresh token");
        }

        UserEntity user = userRepository.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("User", "username", username));

        String newAccessToken = jwtService.generateToken(userDetails);
        String newRefreshToken = jwtService.generateRefreshToken(userDetails);

        log.debug("Refresh token used for user '{}'", username);

        return buildLoginResponse(user, newAccessToken, newRefreshToken);
    }

    /**
     * Logs out a user by adding their current access token to the blacklist.
     *
     * <p>Subsequent requests using the blacklisted token will be rejected by the
     * {@link com.khantrader.erp.auth.filter.JwtAuthenticationFilter}. The token
     * remains in the blacklist until the cache entry expires (matching the token TTL).</p>
     *
     * @param token the JWT access token to blacklist
     */
    public void logout(String token) {
        String username;
        try {
            username = jwtService.extractUsername(token);
        } catch (ErpException e) {
            // Token is already invalid; nothing to blacklist
            log.debug("Logout called with invalid token; ignoring");
            return;
        }

        blacklistToken(token);
        log.info("User '{}' logged out; token blacklisted", username);
    }

    /**
     * Changes an authenticated user's password after verifying their current password.
     *
     * @param request  the password change request
     * @param username the username of the authenticated user making the request
     * @throws ValidationException      if the new password and confirmation do not match
     * @throws BadCredentialsException  if the current password is incorrect
     * @throws EntityNotFoundException  if the user is not found
     */
    @Transactional
    public void changePassword(ChangePasswordRequest request, String username) {
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new ValidationException("confirmPassword",
                    "New password and confirmation password do not match");
        }

        UserEntity user = userRepository.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("User", "username", username));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadCredentialsException("Current password is incorrect");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        log.info("Password changed for user '{}'", username);
    }

    /**
     * Creates a new ERP user account.
     *
     * @param request the user creation request
     * @return the newly created user as a {@link UserDto}
     * @throws ValidationException     if the username or email is already taken
     * @throws EntityNotFoundException if a specified role or company is not found
     */
    @Transactional
    public UserDto createUser(CreateUserRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new ValidationException("username",
                    "Username '" + request.username() + "' is already taken");
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new ValidationException("email",
                    "Email '" + request.email() + "' is already registered");
        }

        CompanyEntity company = entityManager.find(CompanyEntity.class, request.companyId());
        if (company == null) {
            throw new EntityNotFoundException("Company", request.companyId());
        }

        Set<RoleEntity> roles = new HashSet<>();
        if (request.roleNames() != null) {
            for (String roleName : request.roleNames()) {
                RoleEntity role = roleRepository.findByRoleName(roleName)
                        .orElseThrow(() -> new EntityNotFoundException("Role", "roleName", roleName));
                roles.add(role);
            }
        }

        UserEntity user = UserEntity.builder()
                .username(request.username())
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName())
                .company(company)
                .roles(roles)
                .enabled(true)
                .accountLocked(false)
                .failedAttempts(0)
                .build();

        UserEntity saved = userRepository.save(user);
        log.info("Created user '{}' with {} role(s)", request.username(), roles.size());

        return toUserDto(saved);
    }

    /**
     * Retrieves the current authenticated user's DTO by username.
     *
     * @param username the username of the current user
     * @return the populated {@link UserDto}
     * @throws EntityNotFoundException if the user is not found
     */
    @Transactional(readOnly = true)
    public UserDto getCurrentUserDto(String username) {
        UserEntity user = userRepository.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("User", "username", username));
        return toUserDto(user);
    }

    /**
     * Converts a {@link UserEntity} to a {@link UserDto}.
     *
     * @param user the entity to convert
     * @return the populated DTO
     */
    private UserDto toUserDto(UserEntity user) {
        Set<String> roleNames = user.getRoles().stream()
                .map(RoleEntity::getRoleName)
                .collect(Collectors.toSet());

        Set<String> permissions = user.getRoles().stream()
                .flatMap(r -> r.getPermissions().stream())
                .map(p -> p.getPermissionName())
                .collect(Collectors.toSet());

        return UserDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .companyId(user.getCompany().getId())
                .companyName(user.getCompany().getName())
                .enabled(user.isEnabled())
                .accountLocked(user.isAccountLocked())
                .roles(roleNames)
                .permissions(permissions)
                .lastLogin(user.getLastLogin())
                .createdAt(user.getCreatedAt())
                .build();
    }

    /**
     * Builds a {@link LoginResponse} from a user entity and newly generated tokens.
     *
     * @param user         the authenticated user entity
     * @param accessToken  the generated access token
     * @param refreshToken the generated refresh token
     * @return the fully populated login response
     */
    private LoginResponse buildLoginResponse(UserEntity user,
                                             String accessToken, String refreshToken) {
        Set<String> roleNames = user.getRoles().stream()
                .map(RoleEntity::getRoleName)
                .collect(Collectors.toSet());

        Set<String> permissions = user.getRoles().stream()
                .flatMap(r -> r.getPermissions().stream())
                .map(p -> p.getPermissionName())
                .collect(Collectors.toSet());

        LoginResponse.UserInfo userInfo = LoginResponse.UserInfo.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .roles(roleNames)
                .permissions(permissions)
                .build();

        return LoginResponse.builder()
                .token(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(accessTokenExpirationSeconds)
                .user(userInfo)
                .build();
    }

    /**
     * Handles a failed authentication attempt by incrementing the counter
     * and potentially locking the account.
     *
     * @param username the username that failed to authenticate
     */
    private void handleFailedAttempt(String username) {
        userRepository.findByUsername(username).ifPresent(user -> {
            int newFailedAttempts = user.getFailedAttempts() + 1;
            userRepository.incrementFailedAttempts(username);

            if (newFailedAttempts >= MAX_FAILED_ATTEMPTS) {
                userRepository.lockAccount(username);
                log.warn("Account '{}' locked after {} failed login attempts",
                        username, newFailedAttempts);
            } else {
                log.debug("Failed login attempt {} of {} for user '{}'",
                        newFailedAttempts, MAX_FAILED_ATTEMPTS, username);
            }
        });
    }

    /**
     * Adds a token to the blacklist cache.
     *
     * @param token the token to blacklist
     */
    private void blacklistToken(String token) {
        Cache cache = cacheManager.getCache(TOKEN_BLACKLIST_CACHE);
        if (cache != null) {
            cache.put(token, Boolean.TRUE);
        } else {
            log.warn("Token blacklist cache '{}' not found; token not blacklisted",
                    TOKEN_BLACKLIST_CACHE);
        }
    }

    /**
     * Checks whether a token has been added to the blacklist.
     *
     * @param token the token to check
     * @return {@code true} if the token is in the blacklist
     */
    public boolean isTokenBlacklisted(String token) {
        Cache cache = cacheManager.getCache(TOKEN_BLACKLIST_CACHE);
        if (cache == null) return false;
        Cache.ValueWrapper value = cache.get(token);
        return value != null && Boolean.TRUE.equals(value.get());
    }
}
