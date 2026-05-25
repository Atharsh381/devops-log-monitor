package com.devops.logmonitor.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * JPA entity representing a single log entry stored in the database.
 *
 * <p>Maps to the {@code log_entries} table in MySQL. Each row represents
 * one log line ingested either via the REST API or via file upload.</p>
 *
 * <p>Uses Lombok annotations to eliminate boilerplate getters/setters/constructors,
 * and Hibernate's {@code @CreationTimestamp} to auto-populate the timestamp
 * when a record is first persisted.</p>
 */
@Entity
@Table(
    name = "log_entries",
    indexes = {
        // Index on `level` for fast filtering by severity
        @Index(name = "idx_log_level", columnList = "level"),
        // Index on `timestamp` for time-range queries
        @Index(name = "idx_log_timestamp", columnList = "timestamp")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class LogEntry {

    /**
     * Auto-generated primary key (identity strategy delegates to MySQL AUTO_INCREMENT).
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Severity level of this log entry.
     * Stored as a VARCHAR string in MySQL (not an integer ordinal)
     * to ensure human-readable column values.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "level", nullable = false, length = 20)
    private LogLevel level;

    /**
     * The actual log message content.
     * Stored as TEXT to accommodate long stack traces or verbose messages.
     */
    @Column(name = "message", nullable = false, columnDefinition = "TEXT")
    private String message;

    /**
     * The source/origin of this log (e.g. service name, hostname, filename).
     * Populated automatically during file upload; defaults to "API" for
     * manually submitted entries.
     */
    @Column(name = "source", length = 255)
    private String source;

    /**
     * ISO-8601 timestamp of when this log entry was created.
     * Auto-set by Hibernate on INSERT; never updated after creation.
     */
    @CreationTimestamp
    @Column(name = "timestamp", nullable = false, updatable = false)
    private LocalDateTime timestamp;
}
