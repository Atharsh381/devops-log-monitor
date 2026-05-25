package com.devops.logmonitor.exception;

/**
 * Thrown when a log file cannot be parsed or stored during the upload workflow.
 * Maps to HTTP 422 Unprocessable Entity via the global exception handler.
 *
 * <p>Common causes:</p>
 * <ul>
 *   <li>Empty file submitted</li>
 *   <li>File is not UTF-8 encoded</li>
 *   <li>Unsupported file extension (not .log or .txt)</li>
 *   <li>IO error while reading the multipart stream</li>
 * </ul>
 */
public class FileProcessingException extends RuntimeException {

    /**
     * @param message description of what went wrong during file processing
     */
    public FileProcessingException(String message) {
        super(message);
    }

    /**
     * @param message description of what went wrong
     * @param cause   the underlying exception (e.g. {@link java.io.IOException})
     */
    public FileProcessingException(String message, Throwable cause) {
        super(message, cause);
    }
}
