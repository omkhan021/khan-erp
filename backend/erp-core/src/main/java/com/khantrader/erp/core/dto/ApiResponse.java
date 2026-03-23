package com.khantrader.erp.core.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;

import java.time.Instant;
import java.util.List;

/**
 * Generic API response wrapper used by all ERP REST endpoints.
 *
 * <p>Provides a consistent envelope structure for all API responses, including
 * success status, human-readable message, optional typed payload, optional list
 * of validation errors, and a server-side timestamp.</p>
 *
 * <p>Usage examples:</p>
 * <pre>{@code
 * // Success with data
 * ApiResponse.success("Invoice created", invoiceDto);
 *
 * // Error response
 * ApiResponse.error("Validation failed", errors);
 * }</pre>
 *
 * @param <T> the type of the data payload
 */
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(

        /**
         * Whether the request was processed successfully.
         */
        boolean success,

        /**
         * Human-readable message describing the outcome of the operation.
         */
        String message,

        /**
         * The response payload. Null for error responses.
         */
        T data,

        /**
         * List of field-level or general validation errors. Null for successful responses.
         */
        List<ErrorDetail> errors,

        /**
         * Server-side UTC timestamp when the response was generated.
         */
        Instant timestamp

) {
    /**
     * Creates a successful response with data and a message.
     *
     * @param message descriptive success message
     * @param data    the response payload
     * @param <T>     payload type
     * @return a success {@code ApiResponse}
     */
    public static <T> ApiResponse<T> success(String message, T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .message(message)
                .data(data)
                .timestamp(Instant.now())
                .build();
    }

    /**
     * Creates a successful response with only a message (no data payload).
     *
     * @param message descriptive success message
     * @param <T>     payload type (typically {@code Void})
     * @return a success {@code ApiResponse}
     */
    public static <T> ApiResponse<T> success(String message) {
        return ApiResponse.<T>builder()
                .success(true)
                .message(message)
                .timestamp(Instant.now())
                .build();
    }

    /**
     * Creates an error response with a message and list of error details.
     *
     * @param message descriptive error message
     * @param errors  list of field or general errors
     * @param <T>     payload type (typically {@code Void})
     * @return an error {@code ApiResponse}
     */
    public static <T> ApiResponse<T> error(String message, List<ErrorDetail> errors) {
        return ApiResponse.<T>builder()
                .success(false)
                .message(message)
                .errors(errors)
                .timestamp(Instant.now())
                .build();
    }

    /**
     * Creates an error response with only a message.
     *
     * @param message descriptive error message
     * @param <T>     payload type (typically {@code Void})
     * @return an error {@code ApiResponse}
     */
    public static <T> ApiResponse<T> error(String message) {
        return ApiResponse.<T>builder()
                .success(false)
                .message(message)
                .timestamp(Instant.now())
                .build();
    }
}
