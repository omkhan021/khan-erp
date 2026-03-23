package com.khantrader.erp.core.exception;

import org.springframework.http.HttpStatus;

/**
 * Enumeration of machine-readable error codes used throughout the Khan Trader ERP system.
 *
 * <p>Each constant maps to an appropriate HTTP status code, enabling the
 * {@link GlobalExceptionHandler} to automatically derive the correct response status
 * from an {@link ErpException}.</p>
 *
 * <p>API consumers can use these codes to handle specific error conditions
 * programmatically without relying on message text, which may be internationalised.</p>
 */
public enum ErrorCode {

    // ── 4xx Client Errors ────────────────────────────────────────────────────

    /** One or more request fields failed validation constraints. */
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST),

    /** The requested entity does not exist or has been soft-deleted. */
    ENTITY_NOT_FOUND(HttpStatus.NOT_FOUND),

    /** A record with the same unique key already exists. */
    DUPLICATE_ENTRY(HttpStatus.CONFLICT),

    /** The target fiscal period is closed and does not accept new postings. */
    FISCAL_PERIOD_CLOSED(HttpStatus.UNPROCESSABLE_ENTITY),

    /** Stock quantity is insufficient to fulfil the requested transaction. */
    INSUFFICIENT_STOCK(HttpStatus.UNPROCESSABLE_ENTITY),

    /** The journal entry has already been posted, reversed, or voided. */
    JOURNAL_ALREADY_POSTED(HttpStatus.CONFLICT),

    /** Total debits do not equal total credits in the journal entry. */
    BALANCE_MISMATCH(HttpStatus.UNPROCESSABLE_ENTITY),

    /** The authenticated user is not authorised to perform the requested operation. */
    UNAUTHORIZED(HttpStatus.FORBIDDEN),

    /** Authentication credentials are missing or invalid. */
    AUTHENTICATION_FAILED(HttpStatus.UNAUTHORIZED),

    /** The provided JWT token is expired. */
    TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED),

    /** The provided JWT token is invalid or malformed. */
    TOKEN_INVALID(HttpStatus.UNAUTHORIZED),

    /** The user account has been locked due to too many failed login attempts. */
    ACCOUNT_LOCKED(HttpStatus.FORBIDDEN),

    /** The user account is disabled. */
    ACCOUNT_DISABLED(HttpStatus.FORBIDDEN),

    /** The requested operation is not permitted in the current state of the entity. */
    INVALID_STATE_TRANSITION(HttpStatus.UNPROCESSABLE_ENTITY),

    /** A required configuration value is missing or invalid. */
    CONFIGURATION_ERROR(HttpStatus.INTERNAL_SERVER_ERROR),

    // ── 5xx Server Errors ────────────────────────────────────────────────────

    /** An unexpected internal server error occurred. */
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR),

    /** Report generation failed due to a JasperReports error. */
    REPORT_GENERATION_ERROR(HttpStatus.INTERNAL_SERVER_ERROR),

    /** An external service call (e.g., exchange rate provider) failed. */
    EXTERNAL_SERVICE_ERROR(HttpStatus.BAD_GATEWAY);

    /** The HTTP status that should be returned when this error code is thrown. */
    private final HttpStatus httpStatus;

    ErrorCode(HttpStatus httpStatus) {
        this.httpStatus = httpStatus;
    }

    /**
     * Returns the HTTP status associated with this error code.
     *
     * @return the corresponding {@link HttpStatus}
     */
    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
