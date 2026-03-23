package com.khantrader.erp.ar.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Data transfer object representing an AR customer prepayment for API responses.
 */
public record ArPrepaymentDto(
        Long prepaymentId,
        Long customerId,
        String customerName,
        BigDecimal amount,
        LocalDate receiptDate,
        String status,
        BigDecimal adjustedAmount
) {}
