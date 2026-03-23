package com.khantrader.erp.core.exception;

import com.khantrader.erp.core.dto.ErrorDetail;
import lombok.Getter;

import java.util.List;

/**
 * Exception thrown when business-layer validation rules are violated.
 *
 * <p>Unlike Jakarta Bean Validation exceptions (which are thrown by the framework),
 * this exception is thrown explicitly by service classes when validating business
 * rules that cannot be expressed as field-level annotations (e.g., "total debits must
 * equal total credits", "fiscal period must be open").</p>
 *
 * <p>Carries a list of {@link ErrorDetail} instances, each describing a specific
 * validation failure. This maps to HTTP 400 Bad Request via
 * {@link ErrorCode#VALIDATION_ERROR}.</p>
 */
@Getter
public class ValidationException extends ErpException {

    /**
     * Detailed list of field-level or general validation errors.
     */
    private final List<ErrorDetail> errors;

    /**
     * Constructs a {@code ValidationException} with a list of error details.
     *
     * @param message human-readable summary message
     * @param errors  individual validation error details
     */
    public ValidationException(String message, List<ErrorDetail> errors) {
        super(ErrorCode.VALIDATION_ERROR, message);
        this.errors = List.copyOf(errors);
    }

    /**
     * Constructs a {@code ValidationException} with a single field error.
     *
     * @param fieldName the name of the invalid field
     * @param message   the validation error message for that field
     */
    public ValidationException(String fieldName, String message) {
        super(ErrorCode.VALIDATION_ERROR, message, fieldName);
        this.errors = List.of(ErrorDetail.ofField(fieldName, message));
    }

    /**
     * Constructs a {@code ValidationException} with a single general (non-field) error.
     *
     * @param message human-readable error message
     */
    public ValidationException(String message) {
        super(ErrorCode.VALIDATION_ERROR, message);
        this.errors = List.of(ErrorDetail.ofError(message, ErrorCode.VALIDATION_ERROR.name()));
    }
}
