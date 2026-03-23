package com.khantrader.erp.gl.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Read view of a GL budget record.
 */
public record GlBudgetDto(
        Long id,
        Long companyId,
        Long fiscalYearId,
        Long fiscalPeriodId,
        Long accountId,
        String accountCode,
        String accountName,
        BigDecimal budgetAmount,
        BigDecimal revisedAmount,
        String budgetType,
        String notes,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
