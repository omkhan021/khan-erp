package com.khantrader.erp.gl.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Full Profit and Loss / Income Statement report.
 */
public record ProfitLossReport(
        Long companyId,
        Long fiscalPeriodId,
        boolean ytd,
        List<FinancialReportLine> revenueSection,
        List<FinancialReportLine> expenseSection,
        BigDecimal totalRevenue,
        BigDecimal totalExpenses,
        BigDecimal grossProfit,
        BigDecimal netProfit
) {}
