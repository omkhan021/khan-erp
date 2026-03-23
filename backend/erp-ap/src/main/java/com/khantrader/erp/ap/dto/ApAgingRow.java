package com.khantrader.erp.ap.dto;

import java.math.BigDecimal;

/**
 * A single row in the AP aging report representing one supplier's outstanding balances
 * bucketed by days past due.
 */
public record ApAgingRow(
        Long supplierId,
        String supplierCode,
        String supplierName,
        /** Amount not yet due (within payment terms). */
        BigDecimal current,
        /** Amount 1–30 days overdue. */
        BigDecimal days30,
        /** Amount 31–60 days overdue. */
        BigDecimal days60,
        /** Amount 61–90 days overdue. */
        BigDecimal days90,
        /** Amount 91–120 days overdue. */
        BigDecimal days120,
        /** Amount more than 120 days overdue. */
        BigDecimal days120plus,
        /** Total outstanding balance across all buckets. */
        BigDecimal total
) {}
