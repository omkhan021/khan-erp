package com.khantrader.erp.fa.config;

import org.springframework.context.annotation.Configuration;

/**
 * Spring configuration class for the Khan Trader ERP Fixed Assets module.
 *
 * <p>This class marks the {@code com.khantrader.erp.fa} package for Spring component
 * scanning. It serves as the configuration anchor for the FA module, which will contain:</p>
 * <ul>
 *   <li>Asset register and asset category management</li>
 *   <li>Depreciation calculation (Straight-Line, Declining Balance, Units of Production)</li>
 *   <li>Asset additions, transfers, and disposals</li>
 *   <li>Asset revaluation and impairment processing</li>
 *   <li>GL posting integration via {@link com.khantrader.erp.core.service.GlPostingService}</li>
 * </ul>
 */
@Configuration
public class FaModuleConfig {
}
