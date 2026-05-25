package com.devops.logmonitor.exception;

/**
 * Thrown when a requested {@link com.devops.logmonitor.entity.LogEntry} does not
 * exist in the database. Maps to HTTP 404 Not Found via the global exception handler.
 */
public class LogEntryNotFoundException extends RuntimeException {

    private final Long logId;

    /**
     * @param logId the ID that was searched but not found
     */
    public LogEntryNotFoundException(Long logId) {
        super("Log entry not found with ID: " + logId);
        this.logId = logId;
    }

    public Long getLogId() {
        return logId;
    }
}
