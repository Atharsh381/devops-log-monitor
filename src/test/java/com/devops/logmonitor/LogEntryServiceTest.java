package com.devops.logmonitor;

import com.devops.logmonitor.config.LogClassifier;
import com.devops.logmonitor.dto.LogEntryRequest;
import com.devops.logmonitor.dto.LogEntryResponse;
import com.devops.logmonitor.dto.LogStatsResponse;
import com.devops.logmonitor.entity.LogEntry;
import com.devops.logmonitor.entity.LogLevel;
import com.devops.logmonitor.exception.LogEntryNotFoundException;
import com.devops.logmonitor.repository.LogEntryRepository;
import com.devops.logmonitor.service.LogEntryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link LogEntryService}.
 *
 * <p>Uses Mockito to mock the repository layer so tests run without a
 * real database connection. Each test verifies one specific behaviour
 * of the service in isolation.</p>
 */
@ExtendWith(MockitoExtension.class)
class LogEntryServiceTest {

    @Mock
    private LogEntryRepository repository;

    @Mock
    private LogClassifier classifier;

    @InjectMocks
    private LogEntryService service;

    private LogEntry sampleEntry;

    @BeforeEach
    void setUp() {
        sampleEntry = LogEntry.builder()
                .id(1L)
                .level(LogLevel.ERROR)
                .message("Database connection timeout")
                .source("payment-service")
                .timestamp(LocalDateTime.now())
                .build();
    }

    // ------------------------------------------------------------------
    // createLog
    // ------------------------------------------------------------------

    @Test
    @DisplayName("createLog: should save entry and return response DTO")
    void createLog_savesAndReturnsDto() {
        LogEntryRequest request = LogEntryRequest.builder()
                .level(LogLevel.ERROR)
                .message("Database connection timeout")
                .source("payment-service")
                .build();

        when(repository.save(any(LogEntry.class))).thenReturn(sampleEntry);

        LogEntryResponse result = service.createLog(request);

        assertThat(result).isNotNull();
        assertThat(result.getLevel()).isEqualTo(LogLevel.ERROR);
        assertThat(result.getMessage()).isEqualTo("Database connection timeout");
        assertThat(result.getSource()).isEqualTo("payment-service");
        verify(repository, times(1)).save(any(LogEntry.class));
    }

    @Test
    @DisplayName("createLog: should default source to 'API' when not provided")
    void createLog_defaultsSourceToApi() {
        LogEntryRequest request = LogEntryRequest.builder()
                .level(LogLevel.INFO)
                .message("Application started")
                .build(); // no source

        LogEntry savedEntry = LogEntry.builder()
                .id(2L)
                .level(LogLevel.INFO)
                .message("Application started")
                .source("API")
                .timestamp(LocalDateTime.now())
                .build();

        when(repository.save(any(LogEntry.class))).thenReturn(savedEntry);

        LogEntryResponse result = service.createLog(request);
        assertThat(result.getSource()).isEqualTo("API");
    }

    // ------------------------------------------------------------------
    // getLogById
    // ------------------------------------------------------------------

    @Test
    @DisplayName("getLogById: should return DTO when entry exists")
    void getLogById_returnsDto_whenFound() {
        when(repository.findById(1L)).thenReturn(Optional.of(sampleEntry));

        LogEntryResponse result = service.getLogById(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getLevel()).isEqualTo(LogLevel.ERROR);
    }

    @Test
    @DisplayName("getLogById: should throw LogEntryNotFoundException when not found")
    void getLogById_throwsNotFound_whenMissing() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getLogById(99L))
                .isInstanceOf(LogEntryNotFoundException.class)
                .hasMessageContaining("99");
    }

    // ------------------------------------------------------------------
    // getAllLogs
    // ------------------------------------------------------------------

    @Test
    @DisplayName("getAllLogs: should return empty list when no entries exist")
    void getAllLogs_returnsEmptyList_whenNoEntries() {
        when(repository.findAllByOrderByTimestampDesc()).thenReturn(List.of());

        List<LogEntryResponse> result = service.getAllLogs();

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("getAllLogs: should map all entities to DTOs")
    void getAllLogs_mapsAllEntriesToDtos() {
        when(repository.findAllByOrderByTimestampDesc()).thenReturn(List.of(sampleEntry));

        List<LogEntryResponse> result = service.getAllLogs();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getMessage()).isEqualTo("Database connection timeout");
    }

    // ------------------------------------------------------------------
    // searchLogs
    // ------------------------------------------------------------------

    @Test
    @DisplayName("searchLogs: should delegate to repository with keyword")
    void searchLogs_delegatesToRepository() {
        when(repository.searchByKeyword("timeout")).thenReturn(List.of(sampleEntry));

        List<LogEntryResponse> result = service.searchLogs("timeout");

        assertThat(result).hasSize(1);
        verify(repository).searchByKeyword("timeout");
    }

    @Test
    @DisplayName("searchLogs: should return all logs when keyword is blank")
    void searchLogs_returnsAll_whenKeywordBlank() {
        when(repository.findAllByOrderByTimestampDesc()).thenReturn(List.of(sampleEntry));

        List<LogEntryResponse> result = service.searchLogs("  ");

        assertThat(result).hasSize(1);
        verify(repository, never()).searchByKeyword(any());
    }

    // ------------------------------------------------------------------
    // getStats
    // ------------------------------------------------------------------

    @Test
    @DisplayName("getStats: should trigger alert when errors exceed threshold")
    void getStats_triggersAlert_whenErrorsExceedThreshold() {
        when(repository.count()).thenReturn(100L);
        when(repository.countByLevel(LogLevel.ERROR)).thenReturn(15L);    // exceeds default threshold of 10
        when(repository.countByLevel(LogLevel.WARNING)).thenReturn(20L);
        when(repository.countByLevel(LogLevel.INFO)).thenReturn(60L);
        when(repository.countByLevel(LogLevel.CRITICAL)).thenReturn(5L);

        LogStatsResponse stats = service.getStats();

        assertThat(stats.isAlertTriggered()).isTrue();
        assertThat(stats.getAlertMessage()).contains("High error rate detected");
        assertThat(stats.getTotalErrors()).isEqualTo(15L);
    }

    @Test
    @DisplayName("getStats: should NOT trigger alert when errors are within threshold")
    void getStats_noAlert_whenErrorsBelowThreshold() {
        when(repository.count()).thenReturn(100L);
        when(repository.countByLevel(LogLevel.ERROR)).thenReturn(5L);     // within default threshold of 10
        when(repository.countByLevel(LogLevel.WARNING)).thenReturn(20L);
        when(repository.countByLevel(LogLevel.INFO)).thenReturn(70L);
        when(repository.countByLevel(LogLevel.CRITICAL)).thenReturn(5L);

        LogStatsResponse stats = service.getStats();

        assertThat(stats.isAlertTriggered()).isFalse();
        assertThat(stats.getAlertMessage()).isNull();
    }

    // ------------------------------------------------------------------
    // LogClassifier unit tests
    // ------------------------------------------------------------------

    @Test
    @DisplayName("LogClassifier: should classify lines containing 'error' as ERROR")
    void classifier_detectsErrorKeyword() {
        LogClassifier realClassifier = new LogClassifier();
        assertThat(realClassifier.classify("NullPointerException thrown in PaymentService"))
                .isEqualTo(LogLevel.ERROR);
    }

    @Test
    @DisplayName("LogClassifier: should classify lines containing 'fatal' as CRITICAL")
    void classifier_detectsFatalAsCritical() {
        LogClassifier realClassifier = new LogClassifier();
        assertThat(realClassifier.classify("FATAL: JVM out of memory - shutting down"))
                .isEqualTo(LogLevel.CRITICAL);
    }

    @Test
    @DisplayName("LogClassifier: should classify unrecognised lines as INFO")
    void classifier_defaultsToInfo() {
        LogClassifier realClassifier = new LogClassifier();
        assertThat(realClassifier.classify("User admin logged in successfully"))
                .isEqualTo(LogLevel.INFO);
    }

    @Test
    @DisplayName("LogClassifier: should classify 'warn' as WARNING")
    void classifier_detectsWarnAsWarning() {
        LogClassifier realClassifier = new LogClassifier();
        assertThat(realClassifier.classify("WARN: Disk usage at 82%"))
                .isEqualTo(LogLevel.WARNING);
    }
}
