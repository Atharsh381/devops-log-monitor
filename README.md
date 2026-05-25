# DevOps Log Monitoring & Alert System

> An enterprise-grade Spring Boot backend for ingesting, classifying, persisting, and analyzing application logs — with real-time alerting when error rates exceed configurable thresholds.

---

## Table of Contents

1. [Project Overview](#project-overview)
2. [Architecture](#architecture)
3. [Technology Stack](#technology-stack)
4. [Project Structure](#project-structure)
5. [Setup & Installation](#setup--installation)
6. [API Endpoints](#api-endpoints)
7. [Postman Examples](#postman-examples)
8. [Alert System](#alert-system)
9. [File Upload](#file-upload)
10. [Sample Data](#sample-data)
11. [Running Tests](#running-tests)
12. [Design Decisions](#design-decisions)
13. [Future Enhancements](#future-enhancements)

---

## Project Overview

This system provides a complete **DevSecOps-style log monitoring backend** inspired by platforms like AutoRABIT. It is designed to:

- Accept structured log entries via REST API or bulk file upload
- Auto-classify log severity (`INFO` / `WARNING` / `ERROR` / `CRITICAL`)
- Persist all log data to a MySQL database using JPA/Hibernate
- Expose analytics endpoints with real-time error-rate calculations
- Trigger configurable alerts when ERROR counts exceed a threshold
- Return consistent, well-structured JSON responses across all endpoints

This project is built to demonstrate **enterprise-level Spring Boot backend engineering** suitable for a Software Engineering Intern role focused on Java, REST APIs, and scalable systems.

---

## Architecture

The project follows a strict **layered architecture** (also called N-tier architecture):

```
HTTP Request
    │
    ▼
┌──────────────────┐
│   Controller     │  ← Receives HTTP, validates input, delegates to service
└────────┬─────────┘
         │
    ▼
┌──────────────────┐
│    Service       │  ← Business logic: classification, alerting, mapping
└────────┬─────────┘
         │
    ▼
┌──────────────────┐
│   Repository     │  ← Spring Data JPA; all DB access lives here
└────────┬─────────┘
         │
    ▼
┌──────────────────┐
│    MySQL DB      │  ← Stores log_entries table
└──────────────────┘
```

**Cross-cutting layers:**
- `dto/` — Request/Response shapes that decouple the API from JPA entities
- `exception/` — Global exception handler for consistent error responses
- `config/` — CORS, web configuration, and the log classification utility

---

## Technology Stack

| Technology          | Version | Purpose                                  |
|---------------------|---------|------------------------------------------|
| Java                | 17      | Language (LTS, records, sealed classes)  |
| Spring Boot         | 3.2.3   | Application framework                    |
| Spring Data JPA     | 3.2.3   | ORM / repository pattern                 |
| Hibernate           | 6.x     | JPA implementation                       |
| MySQL               | 8.x     | Relational database                      |
| Maven               | 3.9+    | Build tool & dependency management       |
| Lombok              | Latest  | Boilerplate reduction                    |
| Bean Validation     | 3.x     | Request validation (@NotBlank, @Size)    |
| JUnit 5 + Mockito   | Latest  | Unit testing                             |

---

## Project Structure

```
devops-log-monitor/
├── pom.xml                                         ← Maven build file
├── README.md
└── src/
    ├── main/
    │   ├── java/com/devops/logmonitor/
    │   │   ├── LogMonitorApplication.java           ← Spring Boot entry point
    │   │   ├── config/
    │   │   │   ├── WebConfig.java                  ← CORS configuration
    │   │   │   └── LogClassifier.java              ← Log line classifier
    │   │   ├── controller/
    │   │   │   └── LogEntryController.java         ← REST endpoints
    │   │   ├── service/
    │   │   │   └── LogEntryService.java            ← Business logic
    │   │   ├── repository/
    │   │   │   └── LogEntryRepository.java         ← Spring Data JPA
    │   │   ├── entity/
    │   │   │   ├── LogEntry.java                   ← JPA entity
    │   │   │   └── LogLevel.java                   ← Severity enum
    │   │   ├── dto/
    │   │   │   ├── ApiResponse.java                ← Generic response envelope
    │   │   │   ├── LogEntryRequest.java            ← POST body
    │   │   │   ├── LogEntryResponse.java           ← GET response
    │   │   │   ├── LogStatsResponse.java           ← Analytics DTO
    │   │   │   └── FileUploadResponse.java         ← Upload result DTO
    │   │   └── exception/
    │   │       ├── GlobalExceptionHandler.java     ← @RestControllerAdvice
    │   │       ├── LogEntryNotFoundException.java  ← 404 exception
    │   │       └── FileProcessingException.java    ← 422 exception
    │   └── resources/
    │       ├── application.properties              ← DB + app config
    │       └── sample-app.log                     ← Sample log for upload test
    └── test/
        └── java/com/devops/logmonitor/
            └── LogEntryServiceTest.java           ← Unit tests
```

---

## Setup & Installation

### Prerequisites

| Requirement | Version  |
|-------------|----------|
| Java JDK    | 17+      |
| Maven       | 3.9+     |
| MySQL       | 8.0+     |

### Step 1 — Create the MySQL Database

```sql
CREATE DATABASE devops_log_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

> The `createDatabaseIfNotExist=true` parameter in `application.properties` will create it automatically if it doesn't exist when the app starts.

### Step 2 — Configure Database Credentials

Edit `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/devops_log_db?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC
spring.datasource.username=root         ← change to your MySQL username
spring.datasource.password=root         ← change to your MySQL password
```

### Step 3 — Build the Project

```bash
cd devops-log-monitor
mvn clean install
```

### Step 4 — Run the Application

```bash
mvn spring-boot:run
```

Or run the JAR directly:

```bash
java -jar target/log-monitor-1.0.0.jar
```

The API will be available at: **`http://localhost:8080/api/v1`**

---

## API Endpoints

All endpoints are prefixed with `/api/v1`.

### Log Management

| Method | Endpoint             | Description                              | Status |
|--------|----------------------|------------------------------------------|--------|
| POST   | `/logs`              | Create a new log entry                   | 201    |
| GET    | `/logs`              | Get all log entries (newest first)       | 200    |
| GET    | `/logs/{id}`         | Get a specific log entry by ID           | 200    |
| GET    | `/logs/errors`       | Get all ERROR-level entries              | 200    |
| GET    | `/logs/warnings`     | Get all WARNING-level entries            | 200    |
| GET    | `/logs/critical`     | Get all CRITICAL-level entries           | 200    |
| GET    | `/logs/search`       | Search by keyword (`?keyword=timeout`)   | 200    |
| GET    | `/logs/recent`       | Get N most recent logs (`?limit=25`)     | 200    |
| DELETE | `/logs/{id}`         | Delete a specific log entry              | 200    |
| DELETE | `/logs`              | Delete ALL log entries                   | 200    |

### Upload & Analytics

| Method | Endpoint    | Description                                  | Status |
|--------|-------------|----------------------------------------------|--------|
| POST   | `/upload`   | Upload a `.log` or `.txt` file               | 201    |
| GET    | `/stats`    | Get analytics summary + alert status         | 200    |

---

## Postman Examples

### POST /logs — Create a log entry

```
POST http://localhost:8080/api/v1/logs
Content-Type: application/json

{
  "level": "ERROR",
  "message": "Database connection pool exhausted after 30s timeout",
  "source": "payment-service"
}
```

**Response (201 Created):**
```json
{
  "success": true,
  "statusCode": 201,
  "message": "Log entry created successfully",
  "data": {
    "id": 1,
    "level": "ERROR",
    "message": "Database connection pool exhausted after 30s timeout",
    "source": "payment-service",
    "timestamp": "2024-03-15T14:32:07"
  },
  "timestamp": "2024-03-15T14:32:07"
}
```

---

### GET /logs/errors — Retrieve error logs

```
GET http://localhost:8080/api/v1/logs/errors
```

---

### GET /logs/search — Keyword search

```
GET http://localhost:8080/api/v1/logs/search?keyword=database
```

---

### POST /upload — Upload log file

```
POST http://localhost:8080/api/v1/upload
Content-Type: multipart/form-data

file = [attach sample-app.log]
```

**Response (201 Created):**
```json
{
  "success": true,
  "statusCode": 201,
  "message": "Log file uploaded and processed successfully",
  "data": {
    "fileName": "sample-app.log",
    "totalLinesProcessed": 28,
    "totalStored": 28,
    "skippedLines": 2,
    "levelBreakdown": {
      "INFO": 15,
      "WARNING": 5,
      "ERROR": 7,
      "CRITICAL": 1
    },
    "message": "File processed successfully"
  }
}
```

---

### GET /stats — Analytics Dashboard

```
GET http://localhost:8080/api/v1/stats
```

**Response (200 OK — alert triggered):**
```json
{
  "success": true,
  "statusCode": 200,
  "message": "ALERT: High error rate detected: 12 errors exceed threshold of 10",
  "data": {
    "totalLogs": 150,
    "totalInfo": 100,
    "totalWarnings": 35,
    "totalErrors": 12,
    "totalCritical": 3,
    "errorRatePercent": 10.0,
    "alertTriggered": true,
    "alertMessage": "High error rate detected: 12 errors exceed threshold of 10"
  }
}
```

---

### Error response example (validation failure)

```
POST http://localhost:8080/api/v1/logs
Content-Type: application/json

{ "message": "missing level field" }
```

**Response (400 Bad Request):**
```json
{
  "success": false,
  "statusCode": 400,
  "message": "Request validation failed",
  "errors": {
    "level": "Log level is required. Accepted values: INFO, WARNING, ERROR, CRITICAL"
  },
  "timestamp": "2024-03-15T14:33:01"
}
```

---

## Alert System

The alert system is threshold-based and evaluates on every `GET /stats` call.

**Configuration in `application.properties`:**
```properties
app.alert.error-threshold=10
```

**Logic:**
- If `ERROR count > threshold` → `alertTriggered: true`
- The alert message is included in both the response `message` field and `data.alertMessage`
- A `WARN`-level log is written to the server console when the alert fires

**To simulate an alert:**
1. POST more than 10 ERROR log entries (or upload the sample log file)
2. Call `GET /stats` — the response will include the alert

---

## File Upload

**Endpoint:** `POST /api/v1/upload`  
**Content-Type:** `multipart/form-data`  
**Form field:** `file`  
**Accepted extensions:** `.log`, `.txt`  
**Max file size:** 10 MB (configurable in application.properties)

**Classification rules (applied per line):**

| Level    | Keyword triggers                                          |
|----------|----------------------------------------------------------|
| CRITICAL | `critical`, `fatal`, `emerg`, `panic`                    |
| ERROR    | `error`, `exception`, `fail`, `failure`, `severe`        |
| WARNING  | `warn`, `warning`, `deprecated`, `caution`, `notice`     |
| INFO     | *(default — all other non-empty lines)*                  |

Lines longer than 5000 characters are automatically truncated. Empty lines are skipped. Entries are batch-inserted (500 per flush) for performance.

---

## Sample Data

A sample log file is included at `src/main/resources/sample-app.log`. It contains 30 realistic log lines across all severity levels and can be uploaded directly to the `/upload` endpoint for testing.

**To seed data via curl:**

```bash
curl -X POST http://localhost:8080/api/v1/logs \
  -H "Content-Type: application/json" \
  -d '{"level":"ERROR","message":"NullPointerException in PaymentService","source":"payment-service"}'

curl -X POST http://localhost:8080/api/v1/logs \
  -H "Content-Type: application/json" \
  -d '{"level":"WARNING","message":"Disk usage at 82 percent","source":"monitoring-agent"}'

curl -X POST http://localhost:8080/api/v1/logs \
  -H "Content-Type: application/json" \
  -d '{"level":"CRITICAL","message":"JVM heap space exhausted","source":"app-server"}'
```

**To upload the sample file:**

```bash
curl -X POST http://localhost:8080/api/v1/upload \
  -F "file=@src/main/resources/sample-app.log"
```

---

## Running Tests

```bash
mvn test
```

Tests cover:
- `createLog` — entity persistence and DTO mapping
- `getLogById` — found and not-found cases
- `searchLogs` — keyword and blank-keyword behaviour
- `getStats` — alert triggered / not triggered scenarios
- `LogClassifier` — keyword detection for all four levels

---

## Design Decisions

| Decision | Rationale |
|----------|-----------|
| Constructor injection | Explicit dependencies; easier to mock in unit tests |
| DTO layer | Decouples API contract from JPA entity; allows independent evolution |
| `@RestControllerAdvice` | Single place for all error handling; controllers stay clean |
| `@Transactional(readOnly = true)` | Optimises read performance; write methods override explicitly |
| Enum stored as STRING | Human-readable column values in MySQL (`ERROR` not `2`) |
| Batch insert (500/flush) | Prevents OOM on large file uploads |
| `@CreationTimestamp` | Auto-set by Hibernate; no manual clock code in services |

---

## Future Enhancements

- **Spring Security + JWT** — role-based access (ADMIN vs READ-ONLY)
- **OpenAPI/Swagger UI** — auto-generated interactive API docs
- **Email/Slack alerts** — push notifications when alert fires
- **Pagination** — `Page<LogEntry>` for `/logs` with `?page=0&size=20`
- **Docker + docker-compose** — containerised deployment
- **Spring Actuator** — health checks, metrics, Prometheus integration
- **Kafka integration** — stream log events from microservices in real-time
- **Elasticsearch** — full-text search at scale

---

*Built with Spring Boot 3.2.3 · Java 17 · MySQL 8 · Maven*
