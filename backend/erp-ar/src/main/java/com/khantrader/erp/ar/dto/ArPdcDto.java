package com.khantrader.erp.ar.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Data transfer object representing an AR post-dated cheque for API responses.
 */
public record ArPdcDto(
        Long pdcId,
        Long customerId,
        String customerName,
        String chequeNumber,
        String bankName,
        LocalDate chequeDate,
        BigDecimal amount,
        String status
) {}
