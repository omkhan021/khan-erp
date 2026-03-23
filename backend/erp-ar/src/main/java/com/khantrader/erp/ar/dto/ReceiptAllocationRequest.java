package com.khantrader.erp.ar.dto;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Specifies how much of a receipt should be allocated against a specific invoice.
 */
public record ReceiptAllocationRequest(
        @NotNull Long invoiceId,
        @NotNull BigDecimal amount
) {}
