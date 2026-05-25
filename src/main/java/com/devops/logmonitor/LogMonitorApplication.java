package com.devops.logmonitor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the DevOps Log Monitoring & Alert System.
 *
 * <p>This application provides enterprise-grade log ingestion, classification,
 * storage, and alerting capabilities via a RESTful API. It is inspired by
 * DevSecOps platforms like AutoRABIT and is designed for scalable backend
 * deployment in cloud-native environments.</p>
 *
 * <p><b>Key capabilities:</b></p>
 * <ul>
 *   <li>Structured log storage in MySQL via Spring Data JPA</li>
 *   <li>Real-time log classification (INFO / WARNING / ERROR / CRITICAL)</li>
 *   <li>Bulk log ingestion via .log/.txt file upload</li>
 *   <li>Analytics dashboard endpoint with error-rate alerting</li>
 *   <li>Global exception handling with structured JSON error responses</li>
 * </ul>
 *
 * @author  DevOps Engineering Team
 * @version 1.0.0
 */
@SpringBootApplication
public class LogMonitorApplication {

    public static void main(String[] args) {
        SpringApplication.run(LogMonitorApplication.class, args);
    }
}
