package com.khantrader.erp.ap.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * Request DTO for a single invoice line when creating or updating an invoice.
 */
public record InvoiceLineRequest(

        @NotBlank(message = "Line description is required")
        @Size(max = 500)
        String description,

        @NotNull(message = "Quantity is required")
        @DecimalMin(value = "0.0001", message = "Quantity must be positive")
        @Digits(integer = 14, fraction = 4)
        BigDecimal quantity,

        @NotNull(message = "Unit price is required")
        @DecimalMin(value = "0.00", message = "Unit price cannot be negative")
        @Digits(integer = 14, fraction = 4)
        BigDecimal unitPrice,

        @DecimalMin(value = "0.00") @DecimalMax(value = "100.00")
        @Digits(integer = 3, fraction = 2)
        BigDecimal discountPct,

        @Size(max = 20) String taxCode,

        @DecimalMin(value = "0.00") @DecimalMax(value = "100.00")
        @Digits(integer = 3, fraction = 2)
        BigDecimal taxRate,

        Long glAccountId,

        @Size(max = 50) String costCenter,
        @Size(max = 50) String department,
        @Size(max = 50) String projectCode,
        @Size(max = 50) String poLineRef
) {}
