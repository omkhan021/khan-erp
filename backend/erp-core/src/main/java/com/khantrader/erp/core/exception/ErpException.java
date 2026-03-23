package com.khantrader.erp.core.exception;

import lombok.Getter;

/**
 * Base runtime exception for all domain-level exceptions in the Khan Trader ERP system.
 *
 * <p>All application-specific exceptions must extend this class. It carries an
 * {@link ErrorCode} that maps to an HTTP status code and an optional field name
 * to support field-level error reporting.</p>
 *
 * <p>The {@link GlobalExceptionHandler} intercepts this exception hierarchy and
 * converts it to structured {@link com.khantrader.erp.core.dto.ApiResponse} instances.</p>
 */
@Getter
public class ErpException extends RuntimeException {

    /**
     * Machine-readable error code identifying the type of error.
     */
    private final ErrorCode errorCode;

    /**
     * Optional name of the request field that caused this exception.
     * {@code null} for non-field-specific errors.
     */
    private final String fieldName;

    /**
     * Constructs an {@code ErpException} with an error code and message.
     *
     * @param errorCode the error code
     * @param message   human-readable error description
     */
    public ErpException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
        this.fieldName = null;
    }

    /**
     * Constructs an {@code ErpException} with an error code, message, and field name.
     *
     * @param errorCode the error code
     * @param message   human-readable error description
     * @param fieldName the name of the field that caused the error
     */
    public ErpException(ErrorCode errorCode, String message, String fieldName) {
        super(message);
        this.errorCode = errorCode;
        this.fieldName = fieldName;
    }

    /**
     * Constructs an {@code ErpException} with an error code, message, and root cause.
     *
     * @param errorCode the error code
     * @param message   human-readable error description
     * @param cause     the underlying exception that triggered this error
     */
    public ErpException(ErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        this.fieldName = null;
    }

    /**
     * Constructs an {@code ErpException} with all fields specified.
     *
     * @param errorCode the error code
     * @param message   human-readable error description
     * @param fieldName the name of the field that caused the error
     * @param cause     the underlying exception that triggered this error
     */
    public ErpException(ErrorCode errorCode, String message, String fieldName, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        this.fieldName = fieldName;
    }
}
