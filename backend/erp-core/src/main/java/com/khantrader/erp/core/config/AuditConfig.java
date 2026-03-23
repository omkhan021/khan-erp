package com.khantrader.erp.core.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/**
 * Spring Data JPA Auditing configuration for the Khan Trader ERP system.
 *
 * <p>Enables automatic population of the {@code createdBy} and {@code updatedBy}
 * fields on all entities that extend {@link com.khantrader.erp.core.entity.BaseEntity}.
 * The auditor is derived from the currently authenticated principal in the
 * Spring Security context.</p>
 *
 * <p>If no authenticated user is present (e.g., during system initialisation,
 * Flyway migrations, or batch jobs), the auditor defaults to {@code "SYSTEM"}.</p>
 */
@Slf4j
@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorAware")
public class AuditConfig {

    /** Fallback auditor name used when no authenticated user is found in the security context. */
    private static final String SYSTEM_AUDITOR = "SYSTEM";

    /**
     * Creates the {@link AuditorAware} bean that provides the current auditor's identity.
     *
     * <p>The implementation reads the username from Spring Security's {@code SecurityContextHolder}.
     * For JWT-authenticated requests, the principal name is the username extracted from the token.
     * For unauthenticated contexts (migrations, tests, scheduled tasks), {@code "SYSTEM"} is returned.</p>
     *
     * @return an {@link AuditorAware} instance that resolves to the authenticated username
     */
    @Bean
    public AuditorAware<String> auditorAware() {
        return () -> {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

            if (authentication == null || !authentication.isAuthenticated()) {
                return Optional.of(SYSTEM_AUDITOR);
            }

            String principal = authentication.getName();

            // Treat Spring Security's anonymous user as system
            if ("anonymousUser".equals(principal)) {
                return Optional.of(SYSTEM_AUDITOR);
            }

            return Optional.of(principal);
        };
    }
}
