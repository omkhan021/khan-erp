package com.khantrader.erp.core.dto;

/**
 * Represents a single validation or business rule error in an API response.
 *
 * <p>Used within {@link ApiResponse#errors()} to communicate field-level or
 * general validation failures back to API consumers. The {@code field} is
 * {@code null} for non-field-specific errors.</p>
 *
 * <p>Example JSON representation:</p>
 * <pre>{@code
 * {
 *   "field": "invoiceDate",
 *   "message": "must not be null",
 *   "code": "VALIDATION_ERROR"
 * }
 * }</pre>
 */
public record ErrorDetail(

        /**
         * The name of the request field that caused the error, or {@code null}
         * if the error is not field-specific (e.g., a business rule violation).
         */
        String field,

        /**
         * Human-readable description of the error suitable for display to end users.
         */
        String message,

        /**
         * Machine-readable error code from {@link com.khantrader.erp.core.exception.ErrorCode}
         * to allow clients to handle specific error conditions programmatically.
         */
        String code

) {
    /**
     * Creates an {@code ErrorDetail} for a field-level validation error.
     *
     * @param field   the field name
     * @param message the error message
     * @return a field-scoped {@code ErrorDetail}
     */
    public static ErrorDetail ofField(String field, String message) {
        return new ErrorDetail(field, message, "VALIDATION_ERROR");
    }

    /**
     * Creates an {@code ErrorDetail} for a non-field-specific error with an explicit code.
     *
     * @param message the error message
     * @param code    the error code string
     * @return a general {@code ErrorDetail}
     */
    public static ErrorDetail ofError(String message, String code) {
        return new ErrorDetail(null, message, code);
    }
}
