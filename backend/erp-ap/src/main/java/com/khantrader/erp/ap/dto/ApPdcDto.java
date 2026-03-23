package com.khantrader.erp.ap.dto;

import com.khantrader.erp.ap.entity.ApPdcStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Read DTO for an AP Post-Dated Cheque (PDC) payable.
 */
public record ApPdcDto(
        Long pdcId,
        Long companyId,
        Long supplierId,
        String supplierName,
        String chequeNumber,
        String bankName,
        LocalDate chequeDate,
        BigDecimal amount,
        String currencyCode,
        ApPdcStatus status,
        String description,
        Long paymentId,
        Boolean maturityReminderSent,
        Instant createdAt,
        Instant updatedAt
) {}
