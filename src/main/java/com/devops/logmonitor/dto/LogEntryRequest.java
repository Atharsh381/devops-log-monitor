package com.devops.logmonitor.dto;

import com.devops.logmonitor.entity.LogLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * Data Transfer Object for incoming log creation requests.
 *
 * <p>Decouples the API contract from the JPA entity layer. Clients POST
 * this payload to {@code /logs}; the service maps it to a {@link com.devops.logmonitor.entity.LogEntry}
 * before persisting. Bean Validation annotations enforce input constraints
 * at the controller layer before any business logic runs.</p>
 *
 * <p><b>Example JSON payload:</b></p>
 * <pre>
 * {
 *   "level": "ERROR",
 *   "message": "Database connection pool exhausted",
 *   "source": "payment-service"
 * }
 * </pre>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LogEntryRequest {

    /**
     * Severity level — must be a valid {@link LogLevel} enum value.
     * Accepts: INFO, WARNING, ERROR, CRITICAL (case-sensitive).
     */
    @NotNull(message = "Log level is required. Accepted values: INFO, WARNING, ERROR, CRITICAL")
    private LogLevel level;

    /**
     * Log message body. Must be non-empty and within 5000 characters
     * to prevent abuse and protect database column size.
     */
    @NotBlank(message = "Log message cannot be blank")
    @Size(min = 1, max = 5000, message = "Message must be between 1 and 5000 characters")
    private String message;

    /**
     * Optional identifier for the originating system, service, or file.
     * Defaults to "API" if omitted. Maximum 255 characters.
     */
    @Size(max = 255, message = "Source identifier cannot exceed 255 characters")
    private String source;
}
