package com.khantrader.erp.gl.dto;

import java.math.BigDecimal;

/**
 * Read view of a single GL journal line.
 */
public record GlJournalLineDto(
        Long id,
        Integer lineNumber,
        Long accountId,
        String accountCode,
        String accountName,
        String description,
        BigDecimal debitAmount,
        BigDecimal creditAmount,
        BigDecimal baseDebitAmount,
        BigDecimal baseCreditAmount,
        String costCenter,
        String department,
        String division,
        String projectCode,
        String taxCode,
        String reference
) {}
