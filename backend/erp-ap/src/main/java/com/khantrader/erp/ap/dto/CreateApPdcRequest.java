package com.khantrader.erp.ap.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request DTO for issuing a new Post-Dated Cheque to a vendor.
 */
public record CreateApPdcRequest(

        @NotNull(message = "Supplier ID is required")
        Long supplierId,

        @NotBlank(message = "Cheque number is required")
        @Size(max = 50)
        String chequeNumber,

        @NotBlank(message = "Bank name is required")
        @Size(max = 100)
        String bankName,

        @NotNull(message = "Cheque date is required")
        LocalDate chequeDate,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be positive")
        @Digits(integer = 16, fraction = 2)
        BigDecimal amount,

        @NotBlank(message = "Currency code is required")
        @Size(min = 3, max = 3)
        String currencyCode,

        @Size(max = 200) String description
) {}
