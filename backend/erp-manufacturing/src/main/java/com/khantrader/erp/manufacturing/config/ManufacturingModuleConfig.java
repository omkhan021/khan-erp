package com.khantrader.erp.manufacturing.config;

import org.springframework.context.annotation.Configuration;

/**
 * Spring configuration class for the Khan Trader ERP Manufacturing module.
 *
 * <p>This class marks the {@code com.khantrader.erp.manufacturing} package for Spring component
 * scanning. It serves as the configuration anchor for the Manufacturing module, which will contain:</p>
 * <ul>
 *   <li>Bill of Materials (BOM) management</li>
 *   <li>Work order creation and scheduling</li>
 *   <li>Production routing and work centre management</li>
 *   <li>Material consumption and production cost tracking</li>
 *   <li>Quality control and yield management</li>
 *   <li>GL posting integration via {@link com.khantrader.erp.core.service.GlPostingService}</li>
 * </ul>
 */
@Configuration
public class ManufacturingModuleConfig {
}
