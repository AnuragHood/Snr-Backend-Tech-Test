package com.example.scheduling.dto.response;

import com.example.scheduling.rules.Violation;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Value;

import java.util.List;

/**
 * Response DTO for a single rule violation.
 *
 * <h3>Example JSON:</h3>
 * <pre>{@code
 * {
 *   "rule": "OVERLAP",
 *   "severity": "ERROR",
 *   "message": "Alice Johnson is assigned to overlapping shifts on 2026-03-30",
 *   "affectedEmployeeId": "emp-01",
 *   "affectedShiftIds": ["shf-01", "shf-03"]
 * }
 * }</pre>
 */
@Value
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ViolationResponse {

    /**
     * Rule identifier (e.g., OVERLAP, REST_VIOLATION, SKILL_MISMATCH).
     */
    String rule;

    /**
     * Severity level: ERROR (hard constraint) or WARNING (soft constraint).
     */
    String severity;

    /**
     * Human-readable description of the violation.
     */
    String message;

    /**
     * ID of the affected employee (null for shift-only violations like UNDERSTAFFED).
     */
    String affectedEmployeeId;

    /**
     * IDs of the affected shifts.
     */
    List<String> affectedShiftIds;

    /**
     * Creates a ViolationResponse from a Violation domain object.
     *
     * @param violation the domain violation
     * @return the response DTO
     */
    public static ViolationResponse fromViolation(Violation violation) {
        return ViolationResponse.builder()
            .rule(violation.getRule())
            .severity(violation.getSeverity())
            .message(violation.getMessage())
            .affectedEmployeeId(violation.getAffectedEmployeeId())
            .affectedShiftIds(violation.getAffectedShiftIds())
            .build();
    }
}

