package com.khantrader.erp.ar.dto;

import com.khantrader.erp.ar.entity.ArReceiptMethod;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Request payload for creating a new AR customer receipt.
 */
public record CreateArReceiptRequest(
        @NotNull Long customerId,
        @NotNull Long fiscalPeriodId,
        @NotNull LocalDate receiptDate,
        @NotNull BigDecimal amount,
        @NotNull ArReceiptMethod receiptMethod,
        String bankName,
        String chequeNumber,
        LocalDate chequeDate,
        String currencyCode,
        BigDecimal exchangeRate,
        String description,
        List<ReceiptAllocationRequest> allocations
) {}
