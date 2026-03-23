package com.khantrader.erp.ar.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Data transfer object representing an AR credit note for API responses.
 */
public record ArCreditNoteDto(
        Long creditNoteId,
        String creditNoteNumber,
        Long customerId,
        String customerName,
        LocalDate creditNoteDate,
        BigDecimal amount,
        String status,
        String reason
) {}
