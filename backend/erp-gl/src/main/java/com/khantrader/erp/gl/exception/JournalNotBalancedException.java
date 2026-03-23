package com.khantrader.erp.gl.exception;

import java.math.BigDecimal;

/**
 * Thrown when a journal's total debits do not equal total credits.
 */
public class JournalNotBalancedException extends GlException {

    public JournalNotBalancedException(BigDecimal totalDebit, BigDecimal totalCredit) {
        super(String.format(
                "Journal is not balanced: total debit %s does not equal total credit %s.",
                totalDebit, totalCredit));
    }
}
