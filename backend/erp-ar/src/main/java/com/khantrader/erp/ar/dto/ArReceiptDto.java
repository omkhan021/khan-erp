package com.khantrader.erp.ar.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Data transfer object representing an AR customer receipt for API responses.
 */
public record ArReceiptDto(
        Long receiptId,
        String receiptNumber,
        Long customerId,
        String customerName,
        LocalDate receiptDate,
        BigDecimal amount,
        String receiptMethod,
        String status,
        String currencyCode,
        String description
) {}
