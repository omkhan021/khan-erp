package com.khantrader.erp.ar.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Represents a single row in the AR cash projection report.
 *
 * <p>Rows are sourced either from PDC cheques maturing in the period
 * or from invoice due dates falling within the period.</p>
 */
public record CashProjectionRow(
        LocalDate expectedDate,
        String description,
        Long customerId,
        String customerName,
        BigDecimal amount,
        /** Source of the projection: {@code "PDC"} or {@code "INVOICE"}. */
        String source
) {}
