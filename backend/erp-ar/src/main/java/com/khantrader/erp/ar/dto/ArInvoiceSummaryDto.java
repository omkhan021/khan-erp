package com.khantrader.erp.ar.dto;

import com.khantrader.erp.ar.entity.ArInvoiceStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Lightweight data transfer object for AR invoice list views (no line details).
 */
public record ArInvoiceSummaryDto(
        Long invoiceId,
        String invoiceNumber,
        String customerName,
        LocalDate invoiceDate,
        LocalDate dueDate,
        BigDecimal netAmount,
        BigDecimal balanceAmount,
        ArInvoiceStatus status
) {}
