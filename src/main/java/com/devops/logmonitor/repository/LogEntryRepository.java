package com.devops.logmonitor.repository;

import com.devops.logmonitor.entity.LogEntry;
import com.devops.logmonitor.entity.LogLevel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data JPA repository for {@link LogEntry} persistence operations.
 *
 * <p>Extends {@link JpaRepository} to inherit standard CRUD methods
 * ({@code save}, {@code findById}, {@code findAll}, {@code delete}, etc.)
 * and adds custom query methods for the log-monitoring domain.</p>
 *
 * <p>Spring automatically generates the implementation at runtime —
 * no manual DAO or {@code @Impl} class needed.</p>
 */
@Repository
public interface LogEntryRepository extends JpaRepository<LogEntry, Long> {

    /**
     * Retrieves all log entries matching the given severity level.
     * Used by {@code GET /logs/errors} and {@code GET /logs/warnings}.
     *
     * @param level the {@link LogLevel} to filter by
     * @return ordered list of matching log entries (newest first)
     */
    List<LogEntry> findByLevelOrderByTimestampDesc(LogLevel level);

    /**
     * Full-text keyword search across the {@code message} column.
     * Uses JPQL LOWER() for case-insensitive matching without requiring
     * a MySQL FULLTEXT index — suitable for moderate data volumes.
     *
     * @param keyword the search term (partial match, case-insensitive)
     * @return list of log entries whose message contains the keyword
     */
    @Query("SELECT l FROM LogEntry l WHERE LOWER(l.message) LIKE LOWER(CONCAT('%', :keyword, '%')) ORDER BY l.timestamp DESC")
    List<LogEntry> searchByKeyword(@Param("keyword") String keyword);

    /**
     * Counts entries for a specific severity level.
     * Used in the analytics / stats endpoint.
     *
     * @param level the {@link LogLevel} to count
     * @return total number of entries at this level
     */
    long countByLevel(LogLevel level);

    /**
     * Retrieves all log entries, newest first.
     * Used by {@code GET /logs} to present a time-ordered view.
     *
     * @return all log entries ordered by timestamp descending
     */
    List<LogEntry> findAllByOrderByTimestampDesc();

    /**
     * Retrieves the most recent {@code n} log entries.
     * Useful for dashboard widgets and health-check summaries.
     *
     * @param limit maximum number of records to return
     * @return up to {@code limit} most recent log entries
     */
    @Query(value = "SELECT * FROM log_entries ORDER BY timestamp DESC LIMIT :limit", nativeQuery = true)
    List<LogEntry> findRecentLogs(@Param("limit") int limit);
}
