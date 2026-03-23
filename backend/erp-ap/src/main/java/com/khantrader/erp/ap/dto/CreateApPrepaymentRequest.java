package com.khantrader.erp.ap.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request DTO for recording a vendor prepayment/advance.
 */
public record CreateApPrepaymentRequest(

        @NotNull(message = "Supplier ID is required")
        Long supplierId,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be positive")
        @Digits(integer = 16, fraction = 2)
        BigDecimal amount,

        @NotBlank(message = "Currency code is required")
        @Size(min = 3, max = 3)
        String currencyCode,

        @NotNull(message = "Payment date is required")
        LocalDate paymentDate,

        @Size(max = 500) String description,

        /** Prepayment asset GL account. */
        @NotNull(message = "GL account ID is required")
        Long glAccountId
) {}
