package com.khantrader.erp.ar.config;

import org.springframework.context.annotation.Configuration;

/**
 * Spring configuration class for the Khan Trader ERP Accounts Receivable module.
 *
 * <p>This class marks the {@code com.khantrader.erp.ar} package for Spring component
 * scanning. It serves as the configuration anchor for the AR module, which will contain:</p>
 * <ul>
 *   <li>Customer master data management</li>
 *   <li>Customer invoice and credit note processing</li>
 *   <li>Receipt and payment application</li>
 *   <li>AR aging and overdue collection management</li>
 *   <li>GL posting integration via {@link com.khantrader.erp.core.service.GlPostingService}</li>
 * </ul>
 */
@Configuration
public class ArModuleConfig {
}
