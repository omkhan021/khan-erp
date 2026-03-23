package com.khantrader.erp.ap.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * Represents allocation of a payment amount to a specific invoice.
 */
public record PaymentAllocationRequest(

        @NotNull(message = "Invoice ID is required")
        Long invoiceId,

        @NotNull(message = "Allocated amount is required")
        @DecimalMin(value = "0.01", message = "Allocated amount must be positive")
        @Digits(integer = 16, fraction = 2)
        BigDecimal amount
) {}
