package com.khantrader.erp.gl.exception;

/**
 * Base runtime exception for all General Ledger module errors.
 */
public class GlException extends RuntimeException {

    public GlException(String message) {
        super(message);
    }

    public GlException(String message, Throwable cause) {
        super(message, cause);
    }
}
