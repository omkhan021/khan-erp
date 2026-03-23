package com.khantrader.erp.ap.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Request DTO for creating a new AP vendor invoice.
 */
public record CreateApInvoiceRequest(

        @NotNull(message = "Supplier ID is required")
        Long supplierId,

        @NotBlank(message = "Invoice number is required")
        @Size(max = 30, message = "Invoice number must not exceed 30 characters")
        String invoiceNumber,

        @Size(max = 50) String supplierInvoiceNo,

        @NotNull(message = "Invoice date is required")
        LocalDate invoiceDate,

        @NotNull(message = "Due date is required")
        LocalDate dueDate,

        @NotNull(message = "Fiscal period ID is required")
        Long fiscalPeriodId,

        @NotBlank(message = "Currency code is required")
        @Size(min = 3, max = 3)
        String currencyCode,

        @NotNull(message = "Exchange rate is required")
        @DecimalMin(value = "0.0000001", message = "Exchange rate must be positive")
        @Digits(integer = 12, fraction = 6)
        BigDecimal exchangeRate,

        @Size(max = 500) String description,
        @Size(max = 50) String poRef,

        @NotNull(message = "Invoice lines are required")
        @Size(min = 1, message = "At least one invoice line is required")
        @Valid
        List<InvoiceLineRequest> lines
) {}
