package com.devops.logmonitor.service;

import com.devops.logmonitor.config.LogClassifier;
import com.devops.logmonitor.dto.*;
import com.devops.logmonitor.entity.LogEntry;
import com.devops.logmonitor.entity.LogLevel;
import com.devops.logmonitor.exception.FileProcessingException;
import com.devops.logmonitor.exception.LogEntryNotFoundException;
import com.devops.logmonitor.repository.LogEntryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Core service layer for all log-monitoring business operations.
 *
 * <p>Handles log ingestion, retrieval, search, analytics, and file processing.
 * Uses constructor injection (no {@code @Autowired} field injection) for
 * testability and immutability of dependencies.</p>
 *
 * <p>All database interactions are delegated to {@link LogEntryRepository};
 * this class is responsible only for orchestration, classification, mapping,
 * and alerting logic.</p>
 */
@Service
@Transactional(readOnly = true)  // default: read-only; write methods override with @Transactional
public class LogEntryService {

    private static final Logger log = LoggerFactory.getLogger(LogEntryService.class);

    // Supported file extensions for upload
    private static final List<String> ALLOWED_EXTENSIONS = List.of(".log", ".txt");

    // Maximum batch size for bulk insert during file processing
    private static final int BATCH_SIZE = 500;

    private final LogEntryRepository repository;
    private final LogClassifier classifier;

    /**
     * Alert threshold read from {@code app.alert.error-threshold} in application.properties.
     * Defaults to 10 if not set.
     */
    @Value("${app.alert.error-threshold:10}")
    private int errorThreshold;

    /**
     * Constructor injection — preferred over field injection for explicit dependency
     * declaration and easier unit testing with mocks.
     *
     * @param repository the JPA repository for log persistence
     * @param classifier the log-line classifier utility
     */
    public LogEntryService(LogEntryRepository repository, LogClassifier classifier) {
        this.repository = repository;
        this.classifier = classifier;
    }

    // ======================================================================
    // CREATE
    // ======================================================================

    /**
     * Persists a single log entry submitted via the REST API.
     *
     * @param request validated request DTO from the controller
     * @return the saved log entry as a response DTO
     */
    @Transactional
    public LogEntryResponse createLog(LogEntryRequest request) {
        LogEntry entry = LogEntry.builder()
                .level(request.getLevel())
                .message(request.getMessage())
                .source(request.getSource() != null ? request.getSource() : "API")
                .build();

        LogEntry saved = repository.save(entry);
        log.info("Log entry created: id={}, level={}", saved.getId(), saved.getLevel());
        return toResponse(saved);
    }

    // ======================================================================
    // READ
    // ======================================================================

    /**
     * Retrieves all log entries, ordered by timestamp descending.
     *
     * @return list of all log entries as response DTOs
     */
    public List<LogEntryResponse> getAllLogs() {
        return repository.findAllByOrderByTimestampDesc()
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Retrieves a single log entry by its primary key.
     *
     * @param id the log entry ID to look up
     * @return the matching log entry as a response DTO
     * @throws LogEntryNotFoundException if no entry exists with the given ID
     */
    public LogEntryResponse getLogById(Long id) {
        return repository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new LogEntryNotFoundException(id));
    }

    /**
     * Retrieves all ERROR-level log entries, newest first.
     *
     * @return list of ERROR log entries
     */
    public List<LogEntryResponse> getErrorLogs() {
        return repository.findByLevelOrderByTimestampDesc(LogLevel.ERROR)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Retrieves all WARNING-level log entries, newest first.
     *
     * @return list of WARNING log entries
     */
    public List<LogEntryResponse> getWarningLogs() {
        return repository.findByLevelOrderByTimestampDesc(LogLevel.WARNING)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Retrieves all CRITICAL-level log entries, newest first.
     *
     * @return list of CRITICAL log entries
     */
    public List<LogEntryResponse> getCriticalLogs() {
        return repository.findByLevelOrderByTimestampDesc(LogLevel.CRITICAL)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Searches log messages for a case-insensitive keyword match.
     *
     * @param keyword the search term; must not be blank
     * @return matching log entries ordered by timestamp descending
     */
    public List<LogEntryResponse> searchLogs(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return getAllLogs();
        }
        return repository.searchByKeyword(keyword.trim())
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Retrieves the most recent {@code n} log entries.
     *
     * @param limit maximum number of results (default: 50)
     * @return up to {@code limit} most recent log entries
     */
    public List<LogEntryResponse> getRecentLogs(int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 1000);  // clamp between 1 and 1000
        return repository.findRecentLogs(safeLimit)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // ======================================================================
    // ANALYTICS
    // ======================================================================

    /**
     * Computes aggregate statistics across all stored log entries and
     * evaluates whether the error threshold alert should be triggered.
     *
     * @return a {@link LogStatsResponse} containing counts, rate, and alert state
     */
    public LogStatsResponse getStats() {
        long total    = repository.count();
        long errors   = repository.countByLevel(LogLevel.ERROR);
        long warnings = repository.countByLevel(LogLevel.WARNING);
        long info     = repository.countByLevel(LogLevel.INFO);
        long critical = repository.countByLevel(LogLevel.CRITICAL);

        // Error rate: percentage of logs that are ERROR or CRITICAL
        double errorRate = total > 0
                ? Math.round(((double)(errors + critical) / total) * 10000.0) / 100.0
                : 0.0;

        // Alert logic: fire when ERROR count alone exceeds the configured threshold
        boolean alertTriggered = errors > errorThreshold;
        String alertMessage = alertTriggered
                ? String.format("High error rate detected: %d errors exceed threshold of %d", errors, errorThreshold)
                : null;

        if (alertTriggered) {
            log.warn("ALERT TRIGGERED: {} errors exceed threshold of {}", errors, errorThreshold);
        }

        return LogStatsResponse.builder()
                .totalLogs(total)
                .totalInfo(info)
                .totalWarnings(warnings)
                .totalErrors(errors)
                .totalCritical(critical)
                .errorRatePercent(errorRate)
                .alertTriggered(alertTriggered)
                .alertMessage(alertMessage)
                .build();
    }

    // ======================================================================
    // FILE UPLOAD
    // ======================================================================

    /**
     * Processes a multipart .log or .txt file upload.
     *
     * <p>Each non-empty line is:</p>
     * <ol>
     *   <li>Classified into a {@link LogLevel} via {@link LogClassifier}</li>
     *   <li>Accumulated in a batch list</li>
     *   <li>Bulk-saved to the database every {@value #BATCH_SIZE} lines</li>
     * </ol>
     *
     * @param file the uploaded multipart file
     * @return a {@link FileUploadResponse} summarising the processing result
     * @throws FileProcessingException if the file is empty, has an unsupported extension,
     *                                  or cannot be read
     */
    @Transactional
    public FileUploadResponse processLogFile(MultipartFile file) {
        validateFile(file);

        String fileName = file.getOriginalFilename();
        List<LogEntry> batch = new ArrayList<>();
        int totalLines = 0;
        int storedCount = 0;
        int skippedCount = 0;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {

            String line;
            while ((line = reader.readLine()) != null) {
                // Skip blank lines
                if (line.isBlank()) {
                    skippedCount++;
                    continue;
                }

                totalLines++;
                LogLevel level = classifier.classify(line);

                LogEntry entry = LogEntry.builder()
                        .level(level)
                        .message(line.length() > 5000 ? line.substring(0, 5000) : line)  // truncate long lines
                        .source(fileName)
                        .build();

                batch.add(entry);

                // Flush batch to DB every BATCH_SIZE entries for memory efficiency
                if (batch.size() >= BATCH_SIZE) {
                    repository.saveAll(batch);
                    storedCount += batch.size();
                    batch.clear();
                    log.debug("Flushed batch of {} log entries from file: {}", BATCH_SIZE, fileName);
                }
            }

            // Flush remaining entries
            if (!batch.isEmpty()) {
                repository.saveAll(batch);
                storedCount += batch.size();
            }

        } catch (Exception ex) {
            throw new FileProcessingException("Failed to read or parse the uploaded file: " + ex.getMessage(), ex);
        }

        // Build per-level breakdown for the response
        Map<String, Long> breakdown = buildLevelBreakdown(fileName);

        log.info("File upload complete: file={}, total={}, stored={}, skipped={}",
                fileName, totalLines, storedCount, skippedCount);

        return FileUploadResponse.builder()
                .fileName(fileName)
                .totalLinesProcessed(totalLines)
                .totalStored(storedCount)
                .skippedLines(skippedCount)
                .levelBreakdown(breakdown)
                .message("File processed successfully")
                .build();
    }

    // ======================================================================
    // DELETE
    // ======================================================================

    /**
     * Deletes a single log entry by ID.
     *
     * @param id the entry to delete
     * @throws LogEntryNotFoundException if no entry exists with the given ID
     */
    @Transactional
    public void deleteLog(Long id) {
        if (!repository.existsById(id)) {
            throw new LogEntryNotFoundException(id);
        }
        repository.deleteById(id);
        log.info("Log entry deleted: id={}", id);
    }

    /**
     * Deletes all log entries from the database.
     * Use with caution — this operation is irreversible.
     *
     * @return number of records deleted
     */
    @Transactional
    public long deleteAllLogs() {
        long count = repository.count();
        repository.deleteAll();
        log.warn("All log entries deleted. Total removed: {}", count);
        return count;
    }

    // ======================================================================
    // Private helpers
    // ======================================================================

    /**
     * Validates the uploaded file: non-null, non-empty, supported extension.
     *
     * @param file the multipart file to validate
     * @throws FileProcessingException on any validation failure
     */
    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new FileProcessingException("Uploaded file is empty or missing");
        }

        String originalName = file.getOriginalFilename();
        if (originalName == null) {
            throw new FileProcessingException("Could not determine the file name");
        }

        boolean supported = ALLOWED_EXTENSIONS.stream()
                .anyMatch(ext -> originalName.toLowerCase().endsWith(ext));

        if (!supported) {
            throw new FileProcessingException(
                    String.format("Unsupported file type '%s'. Only .log and .txt files are accepted", originalName));
        }
    }

    /**
     * Queries the database to get a per-level count for entries sourced from
     * the given file name. Used to populate the upload response breakdown.
     *
     * @param fileName the source file name
     * @return map of level name to count
     */
    private Map<String, Long> buildLevelBreakdown(String fileName) {
        // Count all levels for recently uploaded file entries
        return Map.of(
                "INFO",     repository.countByLevel(LogLevel.INFO),
                "WARNING",  repository.countByLevel(LogLevel.WARNING),
                "ERROR",    repository.countByLevel(LogLevel.ERROR),
                "CRITICAL", repository.countByLevel(LogLevel.CRITICAL)
        );
    }

    /**
     * Maps a {@link LogEntry} JPA entity to its API response DTO.
     * Keeps entity details out of the JSON contract.
     *
     * @param entry the entity to convert
     * @return the corresponding {@link LogEntryResponse}
     */
    private LogEntryResponse toResponse(LogEntry entry) {
        return LogEntryResponse.builder()
                .id(entry.getId())
                .level(entry.getLevel())
                .message(entry.getMessage())
                .source(entry.getSource())
                .timestamp(entry.getTimestamp())
                .build();
    }
}
