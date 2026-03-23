package com.khantrader.erp.gl.entity;

/**
 * Classifies the business origin of a General Ledger journal entry.
 */
public enum GlJournalType {
    RECEIPT,
    PAYMENT,
    ADJUSTMENT,
    RECURRING_GENERATED,
    AP_INVOICE,
    AP_PAYMENT,
    AR_INVOICE,
    AR_RECEIPT,
    FA_DEPRECIATION,
    HR_SALARY,
    OPENING_BALANCE,
    CLOSING
}
