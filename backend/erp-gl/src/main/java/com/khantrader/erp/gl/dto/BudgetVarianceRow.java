package com.khantrader.erp.gl.dto;

import java.math.BigDecimal;

/**
 * One row in a budget vs. actual variance report.
 */
public record BudgetVarianceRow(
        String accountCode,
        String accountName,
        String accountType,
        BigDecimal budget,
        BigDecimal revisedBudget,
        BigDecimal actual,
        BigDecimal variance,
        BigDecimal variancePct
) {}
