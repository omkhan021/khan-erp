package com.khantrader.erp.gl.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * A single line in a structured financial statement (P&L or Balance Sheet).
 * {@code indentLevel} controls visual nesting; children hold sub-totals.
 */
public record FinancialReportLine(
        int indentLevel,
        String description,
        BigDecimal amount,
        BigDecimal comparativeAmount,
        boolean isTotalLine,
        List<FinancialReportLine> children
) {}
