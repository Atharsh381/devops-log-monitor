package com.devops.logmonitor.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Generic envelope wrapper for all API responses.
 *
 * <p>Provides a consistent JSON structure across every endpoint so that
 * clients can always depend on the same top-level fields regardless of
 * the specific resource being accessed. Null fields are omitted from
 * serialization via {@link JsonInclude.Include#NON_NULL}.</p>
 *
 * <p><b>Success response:</b></p>
 * <pre>
 * {
 *   "success": true,
 *   "statusCode": 200,
 *   "message": "Log entry created successfully",
 *   "data": { ... },
 *   "timestamp": "2024-03-15T14:32:07"
 * }
 * </pre>
 *
 * <p><b>Error response:</b></p>
 * <pre>
 * {
 *   "success": false,
 *   "statusCode": 400,
 *   "message": "Validation failed",
 *   "errors": { "level": "Log level is required" },
 *   "timestamp": "2024-03-15T14:32:07"
 * }
 * </pre>
 *
 * @param <T> the type of the {@code data} payload
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)  // omit null fields from JSON output
public class ApiResponse<T> {

    /** {@code true} for 2xx responses; {@code false} for error responses. */
    private boolean success;

    /** HTTP status code mirrored in the body for client convenience. */
    private int statusCode;

    /** Human-readable description of the result. */
    private String message;

    /** The response payload — may be a single object or a list. */
    private T data;

    /**
     * Validation error details, present only on 400 Bad Request responses.
     * Keys are field names; values are the constraint violation messages.
     */
    private Object errors;

    /** Server timestamp at the moment the response was generated. */
    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();

    // ------------------------------------------------------------------
    // Convenience factory methods
    // ------------------------------------------------------------------

    /**
     * Creates a successful (2xx) API response.
     *
     * @param message    human-readable success description
     * @param data       the response payload
     * @param statusCode HTTP status code (e.g. 200, 201)
     * @param <T>        payload type
     * @return populated {@link ApiResponse}
     */
    public static <T> ApiResponse<T> success(String message, T data, int statusCode) {
        return ApiResponse.<T>builder()
                .success(true)
                .statusCode(statusCode)
                .message(message)
                .data(data)
                .timestamp(LocalDateTime.now())
                .build();
    }

    /**
     * Creates an error API response.
     *
     * @param message    human-readable error description
     * @param statusCode HTTP status code (e.g. 400, 404, 500)
     * @param errors     optional map of field-level validation errors
     * @param <T>        payload type (typically {@code Void})
     * @return populated {@link ApiResponse}
     */
    public static <T> ApiResponse<T> error(String message, int statusCode, Object errors) {
        return ApiResponse.<T>builder()
                .success(false)
                .statusCode(statusCode)
                .message(message)
                .errors(errors)
                .timestamp(LocalDateTime.now())
                .build();
    }
}
