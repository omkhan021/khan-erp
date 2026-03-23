package com.khantrader.erp.ar.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Request payload for creating or updating an AR customer invoice.
 */
public record CreateArInvoiceRequest(
        @NotNull Long customerId,
        @NotNull Long fiscalPeriodId,
        @NotNull LocalDate invoiceDate,
        @NotNull LocalDate dueDate,
        String customerPoNo,
        String currencyCode,
        BigDecimal exchangeRate,
        String description,
        Long salesOrderId,
        @NotEmpty List<ArInvoiceLineRequest> lines
) {}
