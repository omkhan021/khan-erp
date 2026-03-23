package com.khantrader.erp.gl.dto;

import java.math.BigDecimal;

/**
 * One row in a trial balance report.
 */
public record TrialBalanceRow(
        String accountCode,
        String accountName,
        String accountType,
        BigDecimal openingDr,
        BigDecimal openingCr,
        BigDecimal periodDr,
        BigDecimal periodCr,
        BigDecimal closingDr,
        BigDecimal closingCr
) {}
