package com.devops.logmonitor.exception;

import com.devops.logmonitor.dto.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.HashMap;
import java.util.Map;

/**
 * Centralised exception handling for all REST controllers.
 *
 * <p>{@link RestControllerAdvice} intercepts exceptions thrown anywhere in the
 * controller or service layers and converts them into consistent
 * {@link ApiResponse} JSON payloads. This approach keeps controller methods
 * clean (no try-catch blocks) and ensures clients always receive a
 * standardised error format.</p>
 *
 * <p><b>Handled exception types:</b></p>
 * <ul>
 *   <li>{@link LogEntryNotFoundException} → 404</li>
 *   <li>{@link FileProcessingException} → 422</li>
 *   <li>{@link MethodArgumentNotValidException} → 400 (field-level details)</li>
 *   <li>{@link HttpMessageNotReadableException} → 400 (malformed JSON / bad enum)</li>
 *   <li>{@link MaxUploadSizeExceededException} → 413</li>
 *   <li>{@link MethodArgumentTypeMismatchException} → 400</li>
 *   <li>{@link Exception} (catch-all) → 500</li>
 * </ul>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // ------------------------------------------------------------------
    // Domain exceptions
    // ------------------------------------------------------------------

    /**
     * Handles lookups for log entries that do not exist in the database.
     */
    @ExceptionHandler(LogEntryNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleLogNotFound(LogEntryNotFoundException ex) {
        log.warn("Log entry not found: ID={}", ex.getLogId());
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error(ex.getMessage(), 404, null));
    }

    /**
     * Handles errors during log file parsing or storage.
     */
    @ExceptionHandler(FileProcessingException.class)
    public ResponseEntity<ApiResponse<Void>> handleFileProcessingError(FileProcessingException ex) {
        log.error("File processing error: {}", ex.getMessage(), ex);
        return ResponseEntity
                .status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(ApiResponse.error("File processing failed: " + ex.getMessage(), 422, null));
    }

    // ------------------------------------------------------------------
    // Spring MVC validation exceptions
    // ------------------------------------------------------------------

    /**
     * Handles {@link jakarta.validation.Valid} constraint violations on request bodies.
     * Returns a map of {@code fieldName → errorMessage} in the {@code errors} field.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                fieldErrors.put(error.getField(), error.getDefaultMessage())
        );

        log.warn("Validation failed: {}", fieldErrors);
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error("Request validation failed", 400, fieldErrors));
    }

    /**
     * Handles malformed JSON bodies or invalid enum values in request payloads.
     * E.g., {@code "level": "VERBOSE"} when VERBOSE is not a valid {@code LogLevel}.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnreadableMessage(HttpMessageNotReadableException ex) {
        String detail = ex.getMessage() != null && ex.getMessage().contains("LogLevel")
                ? "Invalid log level. Accepted values: INFO, WARNING, ERROR, CRITICAL"
                : "Malformed request body. Please check your JSON syntax.";

        log.warn("Unreadable HTTP message: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(detail, 400, null));
    }

    /**
     * Handles type mismatches in path variables or request parameters.
     * E.g., passing a string where a Long is expected.
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String message = String.format("Invalid value '%s' for parameter '%s'",
                ex.getValue(), ex.getName());

        log.warn("Type mismatch: {}", message);
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(message, 400, null));
    }

    /**
     * Handles multipart file uploads that exceed the configured size limit
     * ({@code spring.servlet.multipart.max-file-size} in application.properties).
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleFileSizeExceeded(MaxUploadSizeExceededException ex) {
        log.warn("Upload size exceeded: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(ApiResponse.error(
                        "Uploaded file exceeds the maximum allowed size of 10MB", 413, null));
    }

    // ------------------------------------------------------------------
    // Catch-all fallback
    // ------------------------------------------------------------------

    /**
     * Catches any unexpected runtime exceptions not handled above.
     * Logs the full stack trace and returns a generic 500 response to
     * avoid leaking internal implementation details to clients.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpectedError(Exception ex) {
        log.error("Unexpected error: {}", ex.getMessage(), ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error(
                        "An unexpected error occurred. Please contact support.", 500, null));
    }
}
