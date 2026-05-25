package com.devops.logmonitor.dto;

import lombok.*;

/**
 * Data Transfer Object for the analytics/statistics endpoint.
 *
 * <p>Aggregates log counts by severity level and includes an alert
 * flag when the error rate exceeds the configured threshold. This
 * DTO powers the {@code GET /stats} endpoint used by monitoring
 * dashboards and alerting pipelines.</p>
 *
 * <p><b>Example JSON response:</b></p>
 * <pre>
 * {
 *   "totalLogs": 150,
 *   "totalInfo": 100,
 *   "totalWarnings": 35,
 *   "totalErrors": 12,
 *   "totalCritical": 3,
 *   "errorRatePercent": 8.0,
 *   "alertTriggered": true,
 *   "alertMessage": "High error rate detected: 12 errors exceed threshold of 10"
 * }
 * </pre>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LogStatsResponse {

    /** Total number of log entries across all severity levels. */
    private long totalLogs;

    /** Total number of INFO-level entries. */
    private long totalInfo;

    /** Total number of WARNING-level entries. */
    private long totalWarnings;

    /** Total number of ERROR-level entries. */
    private long totalErrors;

    /** Total number of CRITICAL-level entries. */
    private long totalCritical;

    /**
     * Percentage of logs at ERROR or CRITICAL level.
     * Calculated as: {@code (errors + criticals) / totalLogs * 100}
     */
    private double errorRatePercent;

    /**
     * {@code true} when the error count exceeds the configured alert threshold
     * ({@code app.alert.error-threshold} in application.properties).
     */
    private boolean alertTriggered;

    /**
     * Human-readable alert message. Present only when {@code alertTriggered} is true;
     * {@code null} otherwise.
     */
    private String alertMessage;
}
