package com.khantrader.erp.ar.dto;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request payload for recording a new customer prepayment (advance receipt).
 */
public record CreateArPrepaymentRequest(
        @NotNull Long customerId,
        @NotNull BigDecimal amount,
        @NotNull LocalDate receiptDate,
        String description,
        @NotNull Long glAccountId
) {}
