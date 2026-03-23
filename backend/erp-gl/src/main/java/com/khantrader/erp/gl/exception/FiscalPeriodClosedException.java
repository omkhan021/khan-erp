package com.khantrader.erp.gl.exception;

/**
 * Thrown when a journal operation targets a fiscal period that is not open.
 */
public class FiscalPeriodClosedException extends GlException {

    public FiscalPeriodClosedException(Long periodId) {
        super("Fiscal period " + periodId + " is closed and does not accept new postings.");
    }

    public FiscalPeriodClosedException(String message) {
        super(message);
    }
}
