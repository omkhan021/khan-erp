package com.khantrader.erp.ap.dto;

import com.khantrader.erp.ap.entity.ApInvoiceStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Summary read DTO for AP invoice list views (without line items).
 */
public record ApInvoiceSummaryDto(
        Long invoiceId,
        Long supplierId,
        String supplierName,
        String invoiceNumber,
        String supplierInvoiceNo,
        LocalDate invoiceDate,
        LocalDate dueDate,
        String currencyCode,
        BigDecimal netAmount,
        BigDecimal paidAmount,
        BigDecimal balanceAmount,
        ApInvoiceStatus status
) {}
