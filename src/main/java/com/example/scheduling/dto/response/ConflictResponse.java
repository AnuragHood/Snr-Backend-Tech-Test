package com.example.scheduling.dto.response;

import com.example.scheduling.rules.Violation;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Value;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Response DTO for schedule conflict analysis.
 *
 * <p>Used by GET /schedules/{id}/conflicts endpoint.</p>
 *
 * <h3>Example JSON:</h3>
 * <pre>{@code
 * {
 *   "scheduleId": "sch-01",
 *   "evaluatedAt": "2026-03-30T09:00:00Z",
 *   "totalViolations": 3,
 *   "violations": [
 *     {
 *       "rule": "OVERLAP",
 *       "severity": "ERROR",
 *       "message": "Alice Johnson is assigned to overlapping shifts on 2026-03-30",
 *       "affectedEmployeeId": "emp-01",
 *       "affectedShiftIds": ["shf-01", "shf-03"]
 *     },
 *     {
 *       "rule": "REST_VIOLATION",
 *       "severity": "ERROR",
 *       "message": "Bob Smith has only 8.0 hours rest before shift shf-04 (minimum 11 hours required)",
 *       "affectedEmployeeId": "emp-02",
 *       "affectedShiftIds": ["shf-02", "shf-04"]
 *     },
 *     {
 *       "rule": "UNDERSTAFFED",
 *       "severity": "WARNING",
 *       "message": "Shift shf-05 requires 2 employees but only 1 are assigned",
 *       "affectedShiftIds": ["shf-05"]
 *     }
 *   ]
 * }
 * }</pre>
 */
@Value
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ConflictResponse {

    /**
     * ID of the schedule that was evaluated.
     */
    String scheduleId;

    /**
     * Timestamp when the evaluation was performed (ISO-8601 format).
     */
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'", timezone = "UTC")
    Instant evaluatedAt;

    /**
     * Total number of violations found.
     */
    int totalViolations;

    /**
     * List of all violations found in the schedule.
     */
    List<ViolationResponse> violations;

    /**
     * Creates a ConflictResponse from a list of violations.
     *
     * @param scheduleId the schedule ID
     * @param violations the list of violations
     * @return the response DTO
     */
    public static ConflictResponse fromViolations(String scheduleId, List<Violation> violations) {
        List<ViolationResponse> violationResponses = violations.stream()
            .map(ViolationResponse::fromViolation)
            .collect(Collectors.toList());

        return ConflictResponse.builder()
            .scheduleId(scheduleId)
            .evaluatedAt(Instant.now())
            .totalViolations(violationResponses.size())
            .violations(violationResponses)
            .build();
    }
}

