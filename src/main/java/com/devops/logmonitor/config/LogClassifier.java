package com.devops.logmonitor.config;

import com.devops.logmonitor.entity.LogLevel;
import org.springframework.stereotype.Component;

/**
 * Utility component responsible for classifying raw log lines into
 * structured {@link LogLevel} values.
 *
 * <p>Used during the file upload workflow to automatically determine the
 * severity of each line in a .log or .txt file. Classification is based
 * on keyword scanning — a real-world extension would support regex patterns
 * or pluggable classifiers (ML-based, rule-based, etc.).</p>
 *
 * <p><b>Classification rules (evaluated in priority order):</b></p>
 * <ol>
 *   <li>CRITICAL — line contains "critical", "fatal", or "emerg"</li>
 *   <li>ERROR    — line contains "error", "exception", "fail", or "severe"</li>
 *   <li>WARNING  — line contains "warn", "warning", or "deprecated"</li>
 *   <li>INFO     — default level for all other non-empty lines</li>
 * </ol>
 *
 * <p>Matching is case-insensitive.</p>
 */
@Component
public class LogClassifier {

    /**
     * Classifies a single log line string into a {@link LogLevel}.
     *
     * @param line a non-null, non-empty log line from the uploaded file
     * @return the detected {@link LogLevel}; never {@code null}
     */
    public LogLevel classify(String line) {
        if (line == null || line.isBlank()) {
            return LogLevel.INFO;  // safe default
        }

        String lower = line.toLowerCase();

        // Critical check first (highest priority)
        if (containsAny(lower, "critical", "fatal", "emerg", "panic")) {
            return LogLevel.CRITICAL;
        }

        // Error indicators
        if (containsAny(lower, "error", "exception", "fail", "failure", "severe", "stderr")) {
            return LogLevel.ERROR;
        }

        // Warning indicators
        if (containsAny(lower, "warn", "warning", "deprecated", "caution", "notice")) {
            return LogLevel.WARNING;
        }

        // Default — informational
        return LogLevel.INFO;
    }

    /**
     * Checks whether the given {@code text} contains any of the provided {@code keywords}.
     *
     * @param text     lowercase line to search within
     * @param keywords one or more keywords to check for
     * @return {@code true} if at least one keyword is found in {@code text}
     */
    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }
}
