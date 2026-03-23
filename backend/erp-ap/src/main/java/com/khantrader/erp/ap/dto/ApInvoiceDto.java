package com.khantrader.erp.ap.dto;

import com.khantrader.erp.ap.entity.ApInvoiceStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Full read DTO for an AP invoice including all line items.
 */
public record ApInvoiceDto(
        Long invoiceId,
        Long companyId,
        Long supplierId,
        String supplierName,
        String invoiceNumber,
        String supplierInvoiceNo,
        LocalDate invoiceDate,
        LocalDate dueDate,
        Long fiscalPeriodId,
        String currencyCode,
        BigDecimal exchangeRate,
        BigDecimal grossAmount,
        BigDecimal discountAmount,
        BigDecimal taxAmount,
        BigDecimal netAmount,
        BigDecimal paidAmount,
        BigDecimal balanceAmount,
        ApInvoiceStatus status,
        String description,
        String poRef,
        Long glJournalId,
        List<InvoiceLineDto> lines,
        String approvedBy,
        Instant approvedAt,
        String postedBy,
        Instant postedAt,
        Instant createdAt,
        Instant updatedAt
) {}
