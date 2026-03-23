package com.khantrader.erp.ar.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request payload for registering a new post-dated cheque received from a customer.
 */
public record CreateArPdcRequest(
        @NotNull Long customerId,
        @NotBlank String chequeNumber,
        @NotBlank String bankName,
        @NotNull LocalDate chequeDate,
        @NotNull BigDecimal amount,
        String currencyCode,
        String description
) {}
