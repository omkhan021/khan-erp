package com.khantrader.erp.auth.service;

import com.khantrader.erp.core.exception.ErpException;
import com.khantrader.erp.core.exception.ErrorCode;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Service responsible for JSON Web Token (JWT) generation, parsing, and validation
 * for the Khan Trader ERP authentication system.
 *
 * <p>JWT tokens are signed with HMAC-SHA512 using a configurable secret key.
 * Two token types are supported:</p>
 * <ul>
 *   <li><b>Access Token</b> — short-lived (default 24h), carries roles and permissions
 *       as claims for stateless authorisation.</li>
 *   <li><b>Refresh Token</b> — longer-lived (default 7 days), used to obtain a new
 *       access token without re-authentication. Contains only the username.</li>
 * </ul>
 *
 * <p>The secret key must be at least 64 bytes (512 bits) for HS512. Configure via
 * {@code jwt.secret} in {@code application.yml}.</p>
 */
@Slf4j
@Service
public class JwtService {

    /** JWT claim name for user roles. */
    private static final String CLAIM_ROLES = "roles";

    /** JWT claim name for user permissions. */
    private static final String CLAIM_PERMISSIONS = "permissions";

    /** JWT claim name for token type discriminator. */
    private static final String CLAIM_TOKEN_TYPE = "type";

    /** Token type value for access tokens. */
    private static final String TOKEN_TYPE_ACCESS = "access";

    /** Token type value for refresh tokens. */
    private static final String TOKEN_TYPE_REFRESH = "refresh";

    @Value("${jwt.secret}")
    private String secretKey;

    @Value("${jwt.expiration:86400}")
    private long accessTokenExpirationSeconds;

    @Value("${jwt.refresh-expiration:604800}")
    private long refreshTokenExpirationSeconds;

    /**
     * Generates a signed JWT access token for the given user.
     *
     * <p>The token includes the following claims:</p>
     * <ul>
     *   <li>{@code sub} — username</li>
     *   <li>{@code roles} — comma-separated list of role names</li>
     *   <li>{@code permissions} — comma-separated list of permission names</li>
     *   <li>{@code type} — {@code "access"}</li>
     *   <li>{@code iat} — issued-at timestamp</li>
     *   <li>{@code exp} — expiry timestamp</li>
     * </ul>
     *
     * @param userDetails the Spring Security user details
     * @return a signed JWT access token string
     */
    public String generateToken(UserDetails userDetails) {
        List<String> roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .collect(Collectors.toList());

        List<String> permissions = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> !authority.startsWith("ROLE_"))
                .collect(Collectors.toList());

        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put(CLAIM_ROLES, roles);
        extraClaims.put(CLAIM_PERMISSIONS, permissions);
        extraClaims.put(CLAIM_TOKEN_TYPE, TOKEN_TYPE_ACCESS);

        return buildToken(extraClaims, userDetails.getUsername(), accessTokenExpirationSeconds);
    }

    /**
     * Generates a signed JWT refresh token for the given user.
     *
     * <p>The refresh token contains only the subject (username) and type claim.
     * It does not include roles or permissions to minimise the token payload size.</p>
     *
     * @param userDetails the Spring Security user details
     * @return a signed JWT refresh token string
     */
    public String generateRefreshToken(UserDetails userDetails) {
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put(CLAIM_TOKEN_TYPE, TOKEN_TYPE_REFRESH);
        return buildToken(extraClaims, userDetails.getUsername(), refreshTokenExpirationSeconds);
    }

    /**
     * Validates a JWT token against the provided user details.
     *
     * <p>Validation checks:</p>
     * <ol>
     *   <li>The token signature is valid (not tampered).</li>
     *   <li>The token is not expired.</li>
     *   <li>The token's {@code sub} claim matches the username in {@code userDetails}.</li>
     * </ol>
     *
     * @param token       the JWT token string to validate
     * @param userDetails the user details to validate the token against
     * @return {@code true} if the token is valid for this user, {@code false} otherwise
     */
    public boolean validateToken(String token, UserDetails userDetails) {
        try {
            final String username = extractUsername(token);
            return username.equals(userDetails.getUsername()) && !isTokenExpired(token);
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Token validation failed: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Extracts the username ({@code sub} claim) from a JWT token.
     *
     * @param token the JWT token string
     * @return the username from the token's subject claim
     * @throws ErpException with {@link ErrorCode#TOKEN_INVALID} if the token is malformed
     * @throws ErpException with {@link ErrorCode#TOKEN_EXPIRED} if the token is expired
     */
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    /**
     * Extracts a specific claim from a JWT token using the provided resolver function.
     *
     * @param token          the JWT token string
     * @param claimsResolver a function that maps the {@link Claims} object to the desired value
     * @param <T>            the type of the extracted claim value
     * @return the extracted claim value
     * @throws ErpException if the token is invalid or expired
     */
    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    /**
     * Extracts the list of role names from an access token's {@code roles} claim.
     *
     * @param token the JWT access token
     * @return list of role name strings
     */
    @SuppressWarnings("unchecked")
    public List<String> extractRoles(String token) {
        Claims claims = extractAllClaims(token);
        Object rolesObj = claims.get(CLAIM_ROLES);
        if (rolesObj instanceof List<?> list) {
            return (List<String>) list;
        }
        return Collections.emptyList();
    }

    /**
     * Extracts the list of permission names from an access token's {@code permissions} claim.
     *
     * @param token the JWT access token
     * @return list of permission name strings
     */
    @SuppressWarnings("unchecked")
    public List<String> extractPermissions(String token) {
        Claims claims = extractAllClaims(token);
        Object permsObj = claims.get(CLAIM_PERMISSIONS);
        if (permsObj instanceof List<?> list) {
            return (List<String>) list;
        }
        return Collections.emptyList();
    }

    /**
     * Returns the access token expiration in seconds as configured.
     *
     * @return access token lifetime in seconds
     */
    public long getAccessTokenExpirationSeconds() {
        return accessTokenExpirationSeconds;
    }

    /**
     * Builds and signs a JWT token with the given claims.
     *
     * @param extraClaims additional claims to include in the token payload
     * @param subject     the token subject (username)
     * @param expirationSeconds token lifetime in seconds
     * @return the signed JWT token string
     */
    private String buildToken(Map<String, Object> extraClaims, String subject, long expirationSeconds) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationSeconds * 1000L);

        return Jwts.builder()
                .claims(extraClaims)
                .subject(subject)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(getSigningKey(), Jwts.SIG.HS512)
                .compact();
    }

    /**
     * Parses the JWT and extracts all claims from the payload.
     *
     * @param token the JWT token string
     * @return the parsed {@link Claims}
     * @throws ErpException with {@link ErrorCode#TOKEN_EXPIRED} if the token has expired
     * @throws ErpException with {@link ErrorCode#TOKEN_INVALID} for any other JWT error
     */
    private Claims extractAllClaims(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException e) {
            log.debug("JWT token is expired: {}", e.getMessage());
            throw new ErpException(ErrorCode.TOKEN_EXPIRED, "JWT token has expired");
        } catch (JwtException e) {
            log.debug("Invalid JWT token: {}", e.getMessage());
            throw new ErpException(ErrorCode.TOKEN_INVALID, "JWT token is invalid or malformed");
        }
    }

    /**
     * Checks whether a JWT token is expired.
     *
     * @param token the JWT token string
     * @return {@code true} if the token's expiry time is in the past
     */
    private boolean isTokenExpired(String token) {
        try {
            return extractClaim(token, Claims::getExpiration).before(new Date());
        } catch (ErpException e) {
            return true;
        }
    }

    /**
     * Derives the HMAC-SHA512 signing key from the configured secret.
     * The secret is Base64-decoded to obtain the raw key bytes.
     *
     * @return the {@link SecretKey} for JWT signing and verification
     */
    private SecretKey getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
