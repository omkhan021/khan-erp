package com.khantrader.erp.core.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * JPA and transaction management configuration for the Khan Trader ERP system.
 *
 * <p>Enables JPA repository scanning across all ERP modules and activates
 * Spring's annotation-driven transaction management. The base package covers
 * all sub-modules to ensure repositories in each module are discovered by
 * the Spring application context.</p>
 *
 * <p>Transaction management is configured to use the default
 * {@code PlatformTransactionManager}, which wraps the JPA
 * {@code EntityManagerFactory} and Oracle HikariCP data source defined in
 * {@code application.yml}.</p>
 */
@Configuration
@EnableJpaRepositories(basePackages = "com.khantrader.erp")
@EnableTransactionManagement
public class JpaConfig {
    // Spring Boot auto-configuration provides EntityManagerFactory and
    // DataSourceTransactionManager beans. This class activates the
    // necessary annotations so that @Transactional and @Repository work
    // correctly across all ERP modules.
}
