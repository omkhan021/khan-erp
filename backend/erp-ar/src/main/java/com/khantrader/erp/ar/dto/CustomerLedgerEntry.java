package com.khantrader.erp.ar.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Represents a single chronological entry in a customer's ledger.
 *
 * <p>Invoices appear as debits (customer owes money); receipts and credit notes
 * appear as credits (customer account is reduced).</p>
 */
public record CustomerLedgerEntry(
        LocalDate date,
        String description,
        String reference,
        BigDecimal debit,
        BigDecimal credit,
        BigDecimal balance
) {}
