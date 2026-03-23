package com.khantrader.erp.gl.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Represents one debit/credit line within a journal creation request.
 */
public record JournalLineRequest(

        @NotNull(message = "Line number is required")
        @Min(value = 1, message = "Line number must be at least 1")
        Integer lineNumber,

        @NotNull(message = "Account ID is required")
        Long accountId,

        @Size(max = 500)
        String description,

        @NotNull
        @PositiveOrZero(message = "Debit amount must be zero or positive")
        BigDecimal debitAmount,

        @NotNull
        @PositiveOrZero(message = "Credit amount must be zero or positive")
        BigDecimal creditAmount,

        @Size(max = 50)
        String costCenter,

        @Size(max = 50)
        String department,

        @Size(max = 50)
        String division,

        @Size(max = 50)
        String projectCode,

        @Size(max = 20)
        String taxCode,

        @Size(max = 100)
        String reference
) {}
