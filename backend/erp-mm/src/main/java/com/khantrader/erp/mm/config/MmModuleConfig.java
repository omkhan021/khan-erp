package com.khantrader.erp.mm.config;

import org.springframework.context.annotation.Configuration;

/**
 * Spring configuration class for the Khan Trader ERP Materials Management module.
 *
 * <p>This class marks the {@code com.khantrader.erp.mm} package for Spring component
 * scanning. It serves as the configuration anchor for the MM module, which will contain:</p>
 * <ul>
 *   <li>Item/product master data management</li>
 *   <li>Warehouse and location management</li>
 *   <li>Inventory receipts, issues, and transfers</li>
 *   <li>Stock valuation (FIFO, Weighted Average, Standard Cost)</li>
 *   <li>Physical inventory and cycle count management</li>
 *   <li>GL posting integration via {@link com.khantrader.erp.core.service.GlPostingService}</li>
 * </ul>
 */
@Configuration
public class MmModuleConfig {
}
