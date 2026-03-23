package com.khantrader.erp.reports.config;

import org.springframework.context.annotation.Configuration;

/**
 * Spring configuration class for the Khan Trader ERP Reports module.
 *
 * <p>Marks the module for Spring component scanning and acts as a configuration anchor
 * for any future report-specific beans (e.g., JasperReports connection providers,
 * report parameter resolvers, or scheduled report runners).</p>
 */
@Configuration
public class ReportsConfig {
    // JasperReports does not require explicit Spring beans for basic fill/export operations.
    // The ReportService uses JasperReports API directly.
    // Add report-specific configuration beans here as the module grows.
}
