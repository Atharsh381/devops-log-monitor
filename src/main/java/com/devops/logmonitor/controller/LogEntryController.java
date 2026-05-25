package com.devops.logmonitor.controller;

import com.devops.logmonitor.dto.*;
import com.devops.logmonitor.service.LogEntryService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * REST controller exposing all log-monitoring API endpoints.
 *
 * <p>Maps to the base path {@code /logs} (relative to the servlet context
 * {@code /api/v1} configured in application.properties). Uses constructor
 * injection for the service dependency.</p>
 *
 * <p><b>Endpoint summary:</b></p>
 * <pre>
 *  POST   /api/v1/logs                  Create a single log entry
 *  GET    /api/v1/logs                  Retrieve all log entries
 *  GET    /api/v1/logs/{id}             Retrieve a specific log entry
 *  GET    /api/v1/logs/errors           Retrieve ERROR-level entries
 *  GET    /api/v1/logs/warnings         Retrieve WARNING-level entries
 *  GET    /api/v1/logs/critical         Retrieve CRITICAL-level entries
 *  GET    /api/v1/logs/search?keyword=  Keyword search in messages
 *  GET    /api/v1/logs/recent?limit=    Retrieve N most recent entries
 *  DELETE /api/v1/logs/{id}             Delete a specific log entry
 *  DELETE /api/v1/logs                  Delete all log entries
 *  POST   /api/v1/upload                Upload and parse a .log/.txt file
 *  GET    /api/v1/stats                 Analytics and alert dashboard
 * </pre>
 */
@RestController
@RequestMapping
public class LogEntryController {

    private static final Logger log = LoggerFactory.getLogger(LogEntryController.class);

    private final LogEntryService logEntryService;

    /**
     * Constructor injection — makes the dependency explicit and testable.
     *
     * @param logEntryService the service handling all business logic
     */
    public LogEntryController(LogEntryService logEntryService) {
        this.logEntryService = logEntryService;
    }

    // ======================================================================
    // CREATE
    // ======================================================================

    /**
     * Creates and persists a single log entry.
     *
     * <p><b>POST /logs</b></p>
     * <p>Request body is validated via {@code @Valid}; constraint violations
     * are handled by {@link com.devops.logmonitor.exception.GlobalExceptionHandler}.</p>
     *
     * @param request validated log creation payload
     * @return 201 Created with the saved log entry
     */
    @PostMapping("/logs")
    public ResponseEntity<ApiResponse<LogEntryResponse>> createLog(
            @Valid @RequestBody LogEntryRequest request) {

        log.debug("POST /logs — level={}, source={}", request.getLevel(), request.getSource());
        LogEntryResponse response = logEntryService.createLog(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Log entry created successfully", response, 201));
    }

    // ======================================================================
    // READ — collection endpoints
    // ======================================================================

    /**
     * Retrieves all log entries, ordered by timestamp descending.
     *
     * <p><b>GET /logs</b></p>
     *
     * @return 200 OK with list of all log entries
     */
    @GetMapping("/logs")
    public ResponseEntity<ApiResponse<List<LogEntryResponse>>> getAllLogs() {
        List<LogEntryResponse> logs = logEntryService.getAllLogs();
        String message = logs.isEmpty() ? "No log entries found" : logs.size() + " log entries retrieved";
        return ResponseEntity.ok(ApiResponse.success(message, logs, 200));
    }

    /**
     * Retrieves a single log entry by primary key.
     *
     * <p><b>GET /logs/{id}</b></p>
     *
     * @param id the log entry ID (path variable)
     * @return 200 OK with the matching entry, or 404 if not found
     */
    @GetMapping("/logs/{id}")
    public ResponseEntity<ApiResponse<LogEntryResponse>> getLogById(@PathVariable Long id) {
        LogEntryResponse response = logEntryService.getLogById(id);
        return ResponseEntity.ok(ApiResponse.success("Log entry retrieved", response, 200));
    }

    /**
     * Retrieves all ERROR-level log entries.
     *
     * <p><b>GET /logs/errors</b></p>
     *
     * @return 200 OK with list of ERROR-level entries
     */
    @GetMapping("/logs/errors")
    public ResponseEntity<ApiResponse<List<LogEntryResponse>>> getErrorLogs() {
        List<LogEntryResponse> errors = logEntryService.getErrorLogs();
        return ResponseEntity.ok(
                ApiResponse.success(errors.size() + " ERROR log(s) retrieved", errors, 200));
    }

    /**
     * Retrieves all WARNING-level log entries.
     *
     * <p><b>GET /logs/warnings</b></p>
     *
     * @return 200 OK with list of WARNING-level entries
     */
    @GetMapping("/logs/warnings")
    public ResponseEntity<ApiResponse<List<LogEntryResponse>>> getWarningLogs() {
        List<LogEntryResponse> warnings = logEntryService.getWarningLogs();
        return ResponseEntity.ok(
                ApiResponse.success(warnings.size() + " WARNING log(s) retrieved", warnings, 200));
    }

    /**
     * Retrieves all CRITICAL-level log entries.
     *
     * <p><b>GET /logs/critical</b></p>
     *
     * @return 200 OK with list of CRITICAL-level entries
     */
    @GetMapping("/logs/critical")
    public ResponseEntity<ApiResponse<List<LogEntryResponse>>> getCriticalLogs() {
        List<LogEntryResponse> critical = logEntryService.getCriticalLogs();
        return ResponseEntity.ok(
                ApiResponse.success(critical.size() + " CRITICAL log(s) retrieved", critical, 200));
    }

    /**
     * Searches log messages by keyword (case-insensitive partial match).
     *
     * <p><b>GET /logs/search?keyword={term}</b></p>
     *
     * @param keyword the search term; if blank, returns all logs
     * @return 200 OK with matching entries
     */
    @GetMapping("/logs/search")
    public ResponseEntity<ApiResponse<List<LogEntryResponse>>> searchLogs(
            @RequestParam(value = "keyword", defaultValue = "") String keyword) {

        List<LogEntryResponse> results = logEntryService.searchLogs(keyword);
        String message = keyword.isBlank()
                ? "Returned all logs (no keyword provided)"
                : results.size() + " log(s) matched keyword: '" + keyword + "'";
        return ResponseEntity.ok(ApiResponse.success(message, results, 200));
    }

    /**
     * Retrieves the N most recent log entries.
     *
     * <p><b>GET /logs/recent?limit={n}</b></p>
     *
     * @param limit max results to return; defaults to 50, clamped to 1–1000
     * @return 200 OK with up to {@code limit} most recent entries
     */
    @GetMapping("/logs/recent")
    public ResponseEntity<ApiResponse<List<LogEntryResponse>>> getRecentLogs(
            @RequestParam(value = "limit", defaultValue = "50") int limit) {

        List<LogEntryResponse> recent = logEntryService.getRecentLogs(limit);
        return ResponseEntity.ok(
                ApiResponse.success("Retrieved " + recent.size() + " most recent log(s)", recent, 200));
    }

    // ======================================================================
    // DELETE
    // ======================================================================

    /**
     * Deletes a single log entry by ID.
     *
     * <p><b>DELETE /logs/{id}</b></p>
     *
     * @param id the ID of the entry to delete
     * @return 200 OK on success, or 404 if not found
     */
    @DeleteMapping("/logs/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteLog(@PathVariable Long id) {
        logEntryService.deleteLog(id);
        return ResponseEntity.ok(
                ApiResponse.success("Log entry " + id + " deleted successfully", null, 200));
    }

    /**
     * Deletes ALL log entries from the database.
     *
     * <p><b>DELETE /logs</b></p>
     * <p><b>Warning:</b> This operation is irreversible. Use with caution in production.</p>
     *
     * @return 200 OK with count of deleted records
     */
    @DeleteMapping("/logs")
    public ResponseEntity<ApiResponse<String>> deleteAllLogs() {
        long deleted = logEntryService.deleteAllLogs();
        return ResponseEntity.ok(
                ApiResponse.success("All log entries deleted", deleted + " records removed", 200));
    }

    // ======================================================================
    // FILE UPLOAD
    // ======================================================================

    /**
     * Accepts a .log or .txt file upload, parses each line, auto-classifies
     * the severity, and stores all valid entries in the database.
     *
     * <p><b>POST /upload</b></p>
     * <p>Content-Type: {@code multipart/form-data}</p>
     * <p>Form field name: {@code file}</p>
     *
     * @param file the uploaded multipart file
     * @return 201 Created with a breakdown of processed log lines
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<FileUploadResponse>> uploadLogFile(
            @RequestParam("file") MultipartFile file) {

        log.info("POST /upload — file={}, size={}B",
                file.getOriginalFilename(), file.getSize());

        FileUploadResponse response = logEntryService.processLogFile(file);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Log file uploaded and processed successfully", response, 201));
    }

    // ======================================================================
    // ANALYTICS
    // ======================================================================

    /**
     * Returns aggregate statistics and alert state for all stored log entries.
     *
     * <p><b>GET /stats</b></p>
     * <p>Includes total counts by level, error rate percentage, and an alert
     * flag if the error count exceeds the configured threshold.</p>
     *
     * @return 200 OK with {@link LogStatsResponse}
     */
    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<LogStatsResponse>> getStats() {
        LogStatsResponse stats = logEntryService.getStats();
        String message = stats.isAlertTriggered()
                ? "ALERT: " + stats.getAlertMessage()
                : "System operating within normal parameters";
        return ResponseEntity.ok(ApiResponse.success(message, stats, 200));
    }
}
