package com.khantrader.erp.ar.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request payload for creating a new AR credit note.
 */
public record CreateArCreditNoteRequest(
        @NotNull Long customerId,
        @NotNull LocalDate creditNoteDate,
        @NotNull BigDecimal amount,
        @NotBlank String reason,
        Long originalInvoiceId,
        @NotNull Long fiscalPeriodId
) {}
