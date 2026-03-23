package com.khantrader.erp.gl.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Full Balance Sheet (Statement of Financial Position) report.
 */
public record BalanceSheetReport(
        Long companyId,
        Long fiscalPeriodId,
        List<FinancialReportLine> assetsSection,
        List<FinancialReportLine> liabilitiesSection,
        List<FinancialReportLine> equitySection,
        BigDecimal totalAssets,
        BigDecimal totalLiabilities,
        BigDecimal totalEquity,
        BigDecimal totalLiabilitiesAndEquity
) {}
