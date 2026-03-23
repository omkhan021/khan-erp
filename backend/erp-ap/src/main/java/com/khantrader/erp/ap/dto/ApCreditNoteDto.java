package com.khantrader.erp.ap.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Read DTO for an AP supplier credit note.
 */
public record ApCreditNoteDto(
        Long creditNoteId,
        Long companyId,
        Long supplierId,
        String supplierName,
        String creditNoteNumber,
        LocalDate creditNoteDate,
        BigDecimal amount,
        String reason,
        String status,
        Long originalInvoiceId,
        String originalInvoiceNumber,
        Long glJournalId,
        Instant createdAt,
        Instant updatedAt
) {}
