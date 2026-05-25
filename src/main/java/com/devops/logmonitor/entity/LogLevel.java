package com.devops.logmonitor.entity;

/**
 * Enumeration of supported log severity levels.
 *
 * <p>These levels follow the standard severity hierarchy used across
 * most logging frameworks (Log4j, SLF4J, syslog). They are used for
 * both manual log creation and automatic classification during file upload.</p>
 *
 * <p><b>Severity order (low → high):</b> INFO → WARNING → ERROR → CRITICAL</p>
 */
public enum LogLevel {

    /**
     * Informational messages — normal application flow.
     * Example: "User login successful", "Cache refreshed"
     */
    INFO,

    /**
     * Warning messages — something unexpected but non-breaking occurred.
     * Example: "Disk usage above 75%", "Deprecated API called"
     */
    WARNING,

    /**
     * Error messages — a specific operation failed.
     * Example: "Database connection timeout", "NullPointerException caught"
     */
    ERROR,

    /**
     * Critical messages — system-level failures requiring immediate action.
     * Example: "Out of memory", "Service completely unresponsive"
     */
    CRITICAL
}
