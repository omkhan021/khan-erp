package com.khantrader.erp.core.exception;

/**
 * Exception thrown when an attempt is made to post a journal entry or transaction
 * to a fiscal period that is already closed.
 *
 * <p>This exception maps to HTTP 422 Unprocessable Entity via
 * {@link ErrorCode#FISCAL_PERIOD_CLOSED}.</p>
 *
 * <p>Typical usage:</p>
 * <pre>{@code
 * if (fiscalPeriod.getStatus() == FiscalPeriodStatus.CLOSED) {
 *     throw new FiscalPeriodClosedException(fiscalPeriod.getId());
 * }
 * }</pre>
 */
public class FiscalPeriodClosedException extends ErpException {

    /**
     * Constructs an exception for a specific fiscal period ID.
     *
     * @param fiscalPeriodId the ID of the closed fiscal period
     */
    public FiscalPeriodClosedException(Long fiscalPeriodId) {
        super(ErrorCode.FISCAL_PERIOD_CLOSED,
                String.format("Fiscal period with id '%d' is closed and does not accept new postings",
                        fiscalPeriodId));
    }

    /**
     * Constructs an exception with a descriptive message.
     *
     * @param message human-readable explanation of why posting was rejected
     */
    public FiscalPeriodClosedException(String message) {
        super(ErrorCode.FISCAL_PERIOD_CLOSED, message);
    }
}
