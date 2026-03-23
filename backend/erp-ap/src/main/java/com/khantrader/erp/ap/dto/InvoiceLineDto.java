package com.khantrader.erp.ap.dto;

import java.math.BigDecimal;

/**
 * Read DTO for a single invoice line item.
 */
public record InvoiceLineDto(
        Long lineId,
        Integer lineNumber,
        String description,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal discountPct,
        String taxCode,
        BigDecimal taxRate,
        BigDecimal taxAmount,
        BigDecimal lineTotal,
        Long glAccountId,
        String glAccountCode,
        String costCenter,
        String department,
        String projectCode,
        String poLineRef
) {}
