package com.khantrader.erp;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;

/**
 * Main entry point for the Khan Trader ERP Spring Boot application.
 *
 * <p>This class bootstraps the entire multi-module ERP application.
 * The {@link SpringBootApplication} annotation enables:</p>
 * <ul>
 *   <li>{@code @ComponentScan} — scans {@code com.khantrader.erp} and all sub-packages
 *       across all modules for Spring beans.</li>
 *   <li>{@code @EnableAutoConfiguration} — activates Spring Boot's autoconfiguration
 *       for all detected dependencies (JPA, Security, Web, Cache, etc.).</li>
 *   <li>{@code @Configuration} — marks this as a configuration source.</li>
 * </ul>
 *
 * <p>Configuration is loaded from {@code application.yml} (default profile) and
 * {@code application-prod.yml} (production profile). Environment variables override
 * YAML properties for sensitive values (DB credentials, JWT secret).</p>
 *
 * <p>To run the application:</p>
 * <pre>{@code
 * java -jar erp-api-1.0.0.jar
 * # or with production profile:
 * java -Dspring.profiles.active=prod -jar erp-api-1.0.0.jar
 * }</pre>
 */
@Slf4j
@SpringBootApplication(scanBasePackages = "com.khantrader.erp")
public class ErpApplication {

    private final Environment environment;

    /**
     * Constructs the application with the Spring environment for startup logging.
     *
     * @param environment the Spring environment providing active profiles and properties
     */
    public ErpApplication(Environment environment) {
        this.environment = environment;
    }

    /**
     * Application entry point. Starts the Spring Boot embedded Tomcat server.
     *
     * @param args command-line arguments (passed to Spring Boot for property override support)
     */
    public static void main(String[] args) {
        SpringApplication.run(ErpApplication.class, args);
    }

    /**
     * Logs application startup information after the application context is fully initialized.
     * This includes the active profile, server port, and Swagger UI URL.
     *
     * @param event the application ready event (unused but required for the listener signature)
     */
    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady(ApplicationReadyEvent event) {
        String port = environment.getProperty("server.port", "8080");
        String contextPath = environment.getProperty("server.servlet.context-path", "/");
        String activeProfiles = String.join(", ", environment.getActiveProfiles());

        if (activeProfiles.isBlank()) {
            activeProfiles = "default";
        }

        log.info("=========================================================");
        log.info("  Khan Trader ERP Application Started Successfully");
        log.info("=========================================================");
        log.info("  Active Profile(s) : {}", activeProfiles);
        log.info("  Server Port       : {}", port);
        log.info("  Context Path      : {}", contextPath);
        log.info("  Swagger UI        : http://localhost:{}/swagger-ui.html", port);
        log.info("  API Docs          : http://localhost:{}/v3/api-docs", port);
        log.info("  Health Check      : http://localhost:{}/actuator/health", port);
        log.info("=========================================================");
    }
}
