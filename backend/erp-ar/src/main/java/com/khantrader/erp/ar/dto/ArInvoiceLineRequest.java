package com.khantrader.erp.ar.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Request payload for a single invoice line item when creating or updating an AR invoice.
 */
public record ArInvoiceLineRequest(
        @NotBlank String description,
        @NotNull BigDecimal quantity,
        @NotNull BigDecimal unitPrice,
        BigDecimal discountPct,
        String taxCode,
        BigDecimal taxRate,
        @NotNull Long glAccountId,
        String itemCode,
        String costCenter,
        String department
) {}
