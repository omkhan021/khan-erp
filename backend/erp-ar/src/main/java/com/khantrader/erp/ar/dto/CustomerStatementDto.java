package com.khantrader.erp.ar.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Customer account statement covering a given date range.
 */
public record CustomerStatementDto(
        CustomerDto customer,
        LocalDate from,
        LocalDate to,
        BigDecimal openingBalance,
        List<CustomerLedgerEntry> transactions,
        BigDecimal closingBalance
) {}
