package com.khantrader.erp.hr.config;

import org.springframework.context.annotation.Configuration;

/**
 * Spring configuration class for the Khan Trader ERP Human Resources module.
 *
 * <p>This class marks the {@code com.khantrader.erp.hr} package for Spring component
 * scanning. It serves as the configuration anchor for the HR module, which will contain:</p>
 * <ul>
 *   <li>Employee master data and organisational structure</li>
 *   <li>Payroll processing (salary, allowances, deductions, tax)</li>
 *   <li>Leave management (requests, approvals, balances)</li>
 *   <li>Attendance and timesheet tracking</li>
 *   <li>Employee benefits and provident fund management</li>
 *   <li>GL posting integration via {@link com.khantrader.erp.core.service.GlPostingService}</li>
 * </ul>
 */
@Configuration
public class HrModuleConfig {
}
