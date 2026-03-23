package com.khantrader.erp.auth.filter;

import com.khantrader.erp.auth.service.AuthService;
import com.khantrader.erp.auth.service.JwtService;
import com.khantrader.erp.auth.service.UserDetailsServiceImpl;
import com.khantrader.erp.core.exception.ErpException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Servlet filter that intercepts every HTTP request and authenticates it if a valid
 * JWT Bearer token is present in the {@code Authorization} header.
 *
 * <p>This filter runs once per request and performs the following steps:</p>
 * <ol>
 *   <li>Extracts the JWT token from the {@code Authorization: Bearer <token>} header.</li>
 *   <li>Checks whether the token is in the blacklist (logged-out tokens).</li>
 *   <li>Extracts the username from the token payload.</li>
 *   <li>Loads the user details from the database.</li>
 *   <li>Validates the token (signature, expiry, username match).</li>
 *   <li>Sets the {@link org.springframework.security.core.Authentication} on the
 *       {@link SecurityContextHolder} if all checks pass.</li>
 * </ol>
 *
 * <p>If any step fails (invalid token, expired, blacklisted), the filter does not
 * set an authentication and the request proceeds unauthenticated. Spring Security
 * will then enforce access control based on the security configuration.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final UserDetailsServiceImpl userDetailsService;
    private final AuthService authService;

    /**
     * Extracts and validates the JWT from the request, setting the security context
     * if the token is valid.
     *
     * @param request     the incoming HTTP request
     * @param response    the HTTP response
     * @param filterChain the remaining filter chain
     */
    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain)
            throws ServletException, IOException {

        String token = extractBearerToken(request);

        if (token == null) {
            // No Bearer token present; continue as unauthenticated
            filterChain.doFilter(request, response);
            return;
        }

        // Skip processing if already authenticated (e.g., by another filter)
        if (SecurityContextHolder.getContext().getAuthentication() != null) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            // Check if the token has been blacklisted (logged out)
            if (authService.isTokenBlacklisted(token)) {
                log.debug("Rejected blacklisted JWT token");
                filterChain.doFilter(request, response);
                return;
            }

            String username = jwtService.extractUsername(token);

            if (StringUtils.hasText(username)) {
                UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                if (jwtService.validateToken(token, userDetails)) {
                    UsernamePasswordAuthenticationToken authToken =
                            new UsernamePasswordAuthenticationToken(
                                    userDetails,
                                    null,
                                    userDetails.getAuthorities()
                            );
                    authToken.setDetails(
                            new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                    log.debug("Authenticated user '{}' via JWT", username);
                }
            }
        } catch (ErpException e) {
            // Token expired or invalid — log at debug level to avoid log noise
            log.debug("JWT authentication failed: {}", e.getMessage());
        } catch (Exception e) {
            // Unexpected error during token processing
            log.warn("Unexpected error during JWT authentication: {}", e.getMessage());
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Extracts the JWT token string from the {@code Authorization: Bearer <token>} header.
     *
     * @param request the HTTP request
     * @return the token string, or {@code null} if no valid Bearer header is present
     */
    private String extractBearerToken(HttpServletRequest request) {
        String authHeader = request.getHeader(AUTHORIZATION_HEADER);
        if (StringUtils.hasText(authHeader) && authHeader.startsWith(BEARER_PREFIX)) {
            return authHeader.substring(BEARER_PREFIX.length()).trim();
        }
        return null;
    }
}
