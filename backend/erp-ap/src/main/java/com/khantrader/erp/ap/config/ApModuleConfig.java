package com.khantrader.erp.ap.config;

import org.springframework.context.annotation.Configuration;

/**
 * Spring configuration class for the Khan Trader ERP Accounts Payable module.
 *
 * <p>This class marks the {@code com.khantrader.erp.ap} package for Spring component
 * scanning. It serves as the configuration anchor for the AP module, which will contain:</p>
 * <ul>
 *   <li>Vendor master data management</li>
 *   <li>Vendor invoice capture and approval workflows</li>
 *   <li>Payment processing and reconciliation</li>
 *   <li>AP aging and outstanding payables reporting</li>
 *   <li>GL posting integration via {@link com.khantrader.erp.core.service.GlPostingService}</li>
 * </ul>
 */
@Configuration
public class ApModuleConfig {
}
