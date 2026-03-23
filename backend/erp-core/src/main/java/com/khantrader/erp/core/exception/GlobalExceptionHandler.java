package com.khantrader.erp.core.exception;

import com.khantrader.erp.core.dto.ApiResponse;
import com.khantrader.erp.core.dto.ErrorDetail;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Global exception handler that translates exceptions thrown by controllers and services
 * into structured {@link ApiResponse} HTTP responses.
 *
 * <p>This handler provides centralised error handling for the entire ERP API, ensuring
 * all error responses follow the same envelope format regardless of where an exception
 * originates. It handles:</p>
 * <ul>
 *   <li>ERP domain exceptions ({@link ErpException} hierarchy)</li>
 *   <li>Spring MVC validation exceptions ({@link MethodArgumentNotValidException})</li>
 *   <li>Jakarta Bean Validation exceptions ({@link ConstraintViolationException})</li>
 *   <li>Spring Data integrity violations ({@link DataIntegrityViolationException})</li>
 *   <li>Spring Security access denied ({@link AccessDeniedException})</li>
 *   <li>All other uncaught exceptions → 500 Internal Server Error</li>
 * </ul>
 *
 * <p>Stack traces for unexpected errors are logged at ERROR level. Domain exceptions
 * are logged at WARN level to reduce noise in production logs.</p>
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Handles all {@link ErpException} subclasses by converting them to the appropriate
     * HTTP status code derived from the exception's {@link ErrorCode}.
     *
     * @param ex the ERP domain exception
     * @return a structured error response with the correct HTTP status
     */
    @ExceptionHandler(ErpException.class)
    public ResponseEntity<ApiResponse<Void>> handleErpException(ErpException ex) {
        log.warn("ERP domain exception [{}]: {}", ex.getErrorCode(), ex.getMessage());

        List<ErrorDetail> errors;
        if (ex instanceof ValidationException ve && ve.getErrors() != null) {
            errors = ve.getErrors();
        } else if (ex.getFieldName() != null) {
            errors = List.of(ErrorDetail.ofField(ex.getFieldName(), ex.getMessage()));
        } else {
            errors = List.of(ErrorDetail.ofError(ex.getMessage(), ex.getErrorCode().name()));
        }

        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .success(false)
                .message(ex.getMessage())
                .errors(errors)
                .timestamp(java.time.Instant.now())
                .build();

        return ResponseEntity.status(ex.getErrorCode().getHttpStatus()).body(response);
    }

    /**
     * Handles Spring MVC's {@link MethodArgumentNotValidException} thrown when
     * a {@code @Valid}-annotated controller parameter fails Jakarta Bean Validation.
     * Returns HTTP 400 with field-level error details.
     *
     * @param ex the validation exception from Spring MVC
     * @return HTTP 400 with a list of field errors
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex) {

        List<ErrorDetail> errors = ex.getBindingResult().getAllErrors().stream()
                .map(error -> {
                    if (error instanceof FieldError fieldError) {
                        return ErrorDetail.ofField(fieldError.getField(), fieldError.getDefaultMessage());
                    }
                    return ErrorDetail.ofError(error.getDefaultMessage(), ErrorCode.VALIDATION_ERROR.name());
                })
                .collect(Collectors.toList());

        log.debug("Validation failed for request: {} field error(s)", errors.size());

        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .success(false)
                .message("Request validation failed")
                .errors(errors)
                .timestamp(java.time.Instant.now())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    /**
     * Handles Jakarta Bean Validation's {@link ConstraintViolationException} thrown
     * when method-level or path variable validations fail.
     * Returns HTTP 400 with constraint violation details.
     *
     * @param ex the constraint violation exception
     * @return HTTP 400 with a list of constraint errors
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolation(
            ConstraintViolationException ex) {

        List<ErrorDetail> errors = ex.getConstraintViolations().stream()
                .map(violation -> {
                    // Extract just the field name from the full property path
                    String propertyPath = violation.getPropertyPath().toString();
                    String fieldName = propertyPath.contains(".")
                            ? propertyPath.substring(propertyPath.lastIndexOf('.') + 1)
                            : propertyPath;
                    return ErrorDetail.ofField(fieldName, violation.getMessage());
                })
                .collect(Collectors.toList());

        log.debug("Constraint violation: {} violation(s)", errors.size());

        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .success(false)
                .message("Constraint validation failed")
                .errors(errors)
                .timestamp(java.time.Instant.now())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    /**
     * Handles Spring Data's {@link DataIntegrityViolationException} thrown when
     * a database unique constraint or FK constraint is violated.
     * Returns HTTP 409 Conflict.
     *
     * @param ex the data integrity violation
     * @return HTTP 409 with a conflict error message
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataIntegrityViolation(
            DataIntegrityViolationException ex) {

        log.warn("Data integrity violation: {}", ex.getMostSpecificCause().getMessage());

        String message = "A record with the same unique key already exists";
        // Attempt to provide a more specific message based on constraint name
        String constraintMessage = ex.getMostSpecificCause().getMessage();
        if (constraintMessage != null && constraintMessage.toLowerCase().contains("unique")) {
            message = "Duplicate entry: a record with the same key already exists";
        }

        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .success(false)
                .message(message)
                .errors(List.of(ErrorDetail.ofError(message, ErrorCode.DUPLICATE_ENTRY.name())))
                .timestamp(java.time.Instant.now())
                .build();

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    /**
     * Handles Spring Security's {@link AccessDeniedException} thrown when an authenticated
     * user attempts to access a resource they do not have permission for.
     * Returns HTTP 403 Forbidden.
     *
     * @param ex the access denied exception
     * @return HTTP 403 with an authorisation error
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
        log.warn("Access denied: {}", ex.getMessage());

        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .success(false)
                .message("You do not have permission to perform this action")
                .errors(List.of(ErrorDetail.ofError(
                        "Insufficient permissions", ErrorCode.UNAUTHORIZED.name())))
                .timestamp(java.time.Instant.now())
                .build();

        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }

    /**
     * Handles Spring Security's {@link BadCredentialsException}.
     * Returns HTTP 401 Unauthorized.
     *
     * @param ex the bad credentials exception
     * @return HTTP 401 with an authentication error
     */
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadCredentials(BadCredentialsException ex) {
        log.warn("Authentication failed: bad credentials");

        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .success(false)
                .message("Invalid username or password")
                .errors(List.of(ErrorDetail.ofError(
                        "Invalid credentials", ErrorCode.AUTHENTICATION_FAILED.name())))
                .timestamp(java.time.Instant.now())
                .build();

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    /**
     * Handles Spring Security's {@link LockedException} thrown when a user account is locked.
     * Returns HTTP 403 Forbidden.
     *
     * @param ex the locked exception
     * @return HTTP 403 with an account locked error
     */
    @ExceptionHandler(LockedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccountLocked(LockedException ex) {
        log.warn("Authentication failed: account locked");

        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .success(false)
                .message("Your account has been locked due to too many failed login attempts")
                .errors(List.of(ErrorDetail.ofError(
                        "Account locked", ErrorCode.ACCOUNT_LOCKED.name())))
                .timestamp(java.time.Instant.now())
                .build();

        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }

    /**
     * Handles Spring Security's {@link DisabledException} thrown when a user account is disabled.
     * Returns HTTP 403 Forbidden.
     *
     * @param ex the disabled exception
     * @return HTTP 403 with an account disabled error
     */
    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccountDisabled(DisabledException ex) {
        log.warn("Authentication failed: account disabled");

        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .success(false)
                .message("Your account has been disabled. Please contact the system administrator")
                .errors(List.of(ErrorDetail.ofError(
                        "Account disabled", ErrorCode.ACCOUNT_DISABLED.name())))
                .timestamp(java.time.Instant.now())
                .build();

        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }

    /**
     * Handles {@link MethodArgumentTypeMismatchException} thrown when a path variable
     * or request parameter cannot be converted to the expected type.
     * Returns HTTP 400 Bad Request.
     *
     * @param ex the type mismatch exception
     * @return HTTP 400 with an error describing the invalid parameter
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex) {

        String message = String.format("Parameter '%s' has an invalid value: '%s'",
                ex.getName(), ex.getValue());

        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .success(false)
                .message(message)
                .errors(List.of(ErrorDetail.ofField(ex.getName(), message)))
                .timestamp(java.time.Instant.now())
                .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    /**
     * Catch-all handler for any uncaught {@link Exception}. Logs the full stack trace
     * and returns HTTP 500 Internal Server Error with a generic message.
     * The root cause is not exposed to the client to prevent information leakage.
     *
     * @param ex the unexpected exception
     * @return HTTP 500 with a generic error message
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGenericException(Exception ex) {
        log.error("Unexpected internal error: {}", ex.getMessage(), ex);

        ApiResponse<Void> response = ApiResponse.<Void>builder()
                .success(false)
                .message("An unexpected internal error occurred. Please try again later or contact support")
                .errors(List.of(ErrorDetail.ofError(
                        "Internal server error", ErrorCode.INTERNAL_ERROR.name())))
                .timestamp(java.time.Instant.now())
                .build();

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}
