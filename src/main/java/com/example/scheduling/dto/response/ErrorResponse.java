package com.example.scheduling.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Value;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Standard error response DTO for API errors.
 *
 * <h3>Example JSON (Validation Error):</h3>
 * <pre>{@code
 * {
 *   "timestamp": "2026-03-30T09:00:00Z",
 *   "status": 400,
 *   "error": "Bad Request",
 *   "message": "Validation failed",
 *   "path": "/employees",
 *   "fieldErrors": {
 *     "name": "Name is required",
 *     "email": "Email must be a valid email address"
 *   }
 * }
 * }</pre>
 *
 * <h3>Example JSON (Rule Violation):</h3>
 * <pre>{@code
 * {
 *   "timestamp": "2026-03-30T09:00:00Z",
 *   "status": 400,
 *   "error": "Bad Request",
 *   "message": "Assignment violates business rules",
 *   "path": "/schedules/sch-01/assign",
 *   "violations": [
 *     {
 *       "rule": "OVERLAP",
 *       "severity": "ERROR",
 *       "message": "Alice Johnson is assigned to overlapping shifts on 2026-03-30"
 *     }
 *   ]
 * }
 * }</pre>
 *
 * <h3>Example JSON (Not Found):</h3>
 * <pre>{@code
 * {
 *   "timestamp": "2026-03-30T09:00:00Z",
 *   "status": 404,
 *   "error": "Not Found",
 *   "message": "Employee not found with id: emp-99",
 *   "path": "/employees/emp-99"
 * }
 * }</pre>
 */
@Value
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {

    /**
     * Timestamp when the error occurred (ISO-8601 format).
     */
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'", timezone = "UTC")
    Instant timestamp;

    /**
     * HTTP status code.
     */
    int status;

    /**
     * HTTP status reason phrase (e.g., "Bad Request", "Not Found").
     */
    String error;

    /**
     * Human-readable error message.
     */
    String message;

    /**
     * Request path that caused the error (optional).
     */
    String path;

    /**
     * Field-level validation errors (optional).
     * Key: field name, Value: error message.
     */
    Map<String, String> fieldErrors;

    /**
     * Business rule violations (optional).
     * Used when an assignment fails due to rule violations.
     */
    List<ViolationResponse> violations;

    /**
     * Creates an ErrorResponse for validation errors.
     */
    public static ErrorResponse validationError(String message, String path, Map<String, String> fieldErrors) {
        return ErrorResponse.builder()
            .timestamp(Instant.now())
            .status(400)
            .error("Bad Request")
            .message(message)
            .path(path)
            .fieldErrors(fieldErrors)
            .build();
    }

    /**
     * Creates an ErrorResponse for rule violations.
     */
    public static ErrorResponse ruleViolation(String message, String path, List<ViolationResponse> violations) {
        return ErrorResponse.builder()
            .timestamp(Instant.now())
            .status(400)
            .error("Bad Request")
            .message(message)
            .path(path)
            .violations(violations)
            .build();
    }

    /**
     * Creates an ErrorResponse for not found errors.
     */
    public static ErrorResponse notFound(String message, String path) {
        return ErrorResponse.builder()
            .timestamp(Instant.now())
            .status(404)
            .error("Not Found")
            .message(message)
            .path(path)
            .build();
    }

    /**
     * Creates an ErrorResponse for internal server errors.
     */
    public static ErrorResponse internalError(String message, String path) {
        return ErrorResponse.builder()
            .timestamp(Instant.now())
            .status(500)
            .error("Internal Server Error")
            .message(message)
            .path(path)
            .build();
    }

    /**
     * Creates a generic ErrorResponse.
     */
    public static ErrorResponse of(int status, String error, String message, String path) {
        return ErrorResponse.builder()
            .timestamp(Instant.now())
            .status(status)
            .error(error)
            .message(message)
            .path(path)
            .build();
    }
}

