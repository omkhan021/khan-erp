package com.khantrader.erp.ar.dto;

import java.math.BigDecimal;

/**
 * Data transfer object representing a single line on an AR invoice.
 */
public record ArInvoiceLineDto(
        Long lineId,
        Integer lineNumber,
        String itemCode,
        String description,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal discountPct,
        String taxCode,
        BigDecimal taxRate,
        BigDecimal taxAmount,
        BigDecimal lineTotal,
        Long glAccountId
) {}
