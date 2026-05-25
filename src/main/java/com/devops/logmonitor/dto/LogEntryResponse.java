package com.devops.logmonitor.dto;

import com.devops.logmonitor.entity.LogLevel;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Data Transfer Object for outgoing log entry responses.
 *
 * <p>Represents the sanitized, serializable view of a {@link com.devops.logmonitor.entity.LogEntry}
 * returned to API consumers. Prevents accidental exposure of JPA internals
 * (lazy-loaded proxies, Hibernate-managed fields) and allows the API
 * contract to evolve independently of the database schema.</p>
 *
 * <p><b>Example JSON response:</b></p>
 * <pre>
 * {
 *   "id": 42,
 *   "level": "ERROR",
 *   "message": "Database connection pool exhausted",
 *   "source": "payment-service",
 *   "timestamp": "2024-03-15T14:32:07"
 * }
 * </pre>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LogEntryResponse {

    /** Unique database identifier for this log entry. */
    private Long id;

    /** Severity classification of this log entry. */
    private LogLevel level;

    /** The log message content. */
    private String message;

    /** Originating system, service name, or upload file name. */
    private String source;

    /** UTC timestamp of when this entry was persisted. */
    private LocalDateTime timestamp;
}
