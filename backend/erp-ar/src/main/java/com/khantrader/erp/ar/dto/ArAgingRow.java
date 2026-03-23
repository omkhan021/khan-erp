package com.khantrader.erp.ar.dto;

import java.math.BigDecimal;

/**
 * Represents one customer row in the AR aging report.
 *
 * <p>Outstanding balances are bucketed by how many days the invoice is overdue.</p>
 */
public record ArAgingRow(
        Long customerId,
        String customerCode,
        String customerName,
        /** Not yet due (0 days overdue). */
        BigDecimal current,
        /** 1–30 days overdue. */
        BigDecimal days30,
        /** 31–60 days overdue. */
        BigDecimal days60,
        /** 61–90 days overdue. */
        BigDecimal days90,
        /** 91+ days overdue. */
        BigDecimal days120plus,
        BigDecimal total,
        BigDecimal creditLimit
) {}
