package com.khantrader.erp.ap.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request DTO for creating a supplier credit note.
 */
public record CreateApCreditNoteRequest(

        @NotNull(message = "Supplier ID is required")
        Long supplierId,

        @NotBlank(message = "Credit note number is required")
        @Size(max = 30)
        String creditNoteNumber,

        @NotNull(message = "Credit note date is required")
        LocalDate creditNoteDate,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be positive")
        @Digits(integer = 16, fraction = 2)
        BigDecimal amount,

        @Size(max = 500) String reason,

        /** Optional link to the original invoice being credited. */
        Long originalInvoiceId,

        /** GL account to credit (expense account). */
        Long glAccountId
) {}
