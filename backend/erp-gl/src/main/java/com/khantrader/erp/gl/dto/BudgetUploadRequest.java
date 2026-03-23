package com.khantrader.erp.gl.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/**
 * Single budget line used in the bulk-upload endpoint.
 */
public record BudgetUploadRequest(

        @NotNull(message = "Fiscal year ID is required")
        Long fiscalYearId,

        @NotNull(message = "Fiscal period ID is required")
        Long fiscalPeriodId,

        @NotNull(message = "Account ID is required")
        Long accountId,

        @NotNull
        @PositiveOrZero
        BigDecimal budgetAmount,

        @PositiveOrZero
        BigDecimal revisedAmount,

        String budgetType,

        String notes
) {}
