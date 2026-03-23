package com.khantrader.erp.ap.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Read DTO for an AP prepayment (advance payment to a vendor).
 */
public record ApPrepaymentDto(
        Long prepaymentId,
        Long companyId,
        Long supplierId,
        String supplierName,
        BigDecimal amount,
        String currencyCode,
        LocalDate paymentDate,
        String description,
        String status,
        BigDecimal adjustedAmount,
        BigDecimal remainingAmount,
        Long glAccountId,
        Long glJournalId,
        Instant createdAt,
        Instant updatedAt
) {}
