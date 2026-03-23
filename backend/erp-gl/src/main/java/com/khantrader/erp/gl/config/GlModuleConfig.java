package com.khantrader.erp.gl.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * Spring configuration for the General Ledger module.
 * Component scan covers all sub-packages; scheduling is enabled for recurring journals.
 */
@Configuration
@ComponentScan(basePackages = "com.khantrader.erp.gl")
@EnableScheduling
@EnableTransactionManagement
public class GlModuleConfig {
}
