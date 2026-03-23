package com.khantrader.erp.ap.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A single entry in the supplier ledger statement showing chronological activity
 * with a running balance.
 */
public record ApSupplierLedgerEntry(
        LocalDate date,
        String description,
        String reference,
        String transactionType,
        BigDecimal debit,
        BigDecimal credit,
        BigDecimal balance
) {}
