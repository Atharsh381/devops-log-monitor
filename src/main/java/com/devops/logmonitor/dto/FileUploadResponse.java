package com.devops.logmonitor.dto;

import lombok.*;

import java.util.Map;

/**
 * Data Transfer Object for file upload operation responses.
 *
 * <p>Returned by {@code POST /upload} after a .log or .txt file is
 * processed. Provides a per-level breakdown of how many lines were
 * parsed and stored, along with any lines that could not be classified.</p>
 *
 * <p><b>Example JSON response:</b></p>
 * <pre>
 * {
 *   "fileName": "app-2024-03-15.log",
 *   "totalLinesProcessed": 200,
 *   "totalStored": 198,
 *   "skippedLines": 2,
 *   "levelBreakdown": {
 *     "INFO": 120,
 *     "WARNING": 45,
 *     "ERROR": 30,
 *     "CRITICAL": 3
 *   },
 *   "message": "File processed successfully"
 * }
 * </pre>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileUploadResponse {

    /** Original name of the uploaded file. */
    private String fileName;

    /** Total number of non-empty lines read from the file. */
    private int totalLinesProcessed;

    /** Number of lines successfully classified and stored in the database. */
    private int totalStored;

    /**
     * Number of lines that were skipped (empty lines, comment-only lines,
     * or lines that couldn't be classified to any known level).
     */
    private int skippedLines;

    /**
     * Map of {@code LogLevel.name() → count} showing how many entries
     * were stored per severity level.
     */
    private Map<String, Long> levelBreakdown;

    /** Human-readable summary message for the operation. */
    private String message;
}
