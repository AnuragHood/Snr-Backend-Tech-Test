package com.example.scheduling.dto.response;

import com.example.scheduling.domain.Assignment;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Value;

/**
 * Response DTO for assignment data.
 *
 * <h3>Example JSON:</h3>
 * <pre>{@code
 * {
 *   "id": "asg-001",
 *   "employeeId": "emp-01",
 *   "shiftId": "shf-01",
 *   "scheduleId": "sch-01"
 * }
 * }</pre>
 */
@Value
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AssignmentResponse {

    String id;
    String employeeId;
    String shiftId;
    String scheduleId;

    /**
     * Creates an AssignmentResponse from an Assignment entity.
     *
     * @param assignment the assignment entity
     * @return the response DTO
     */
    public static AssignmentResponse fromEntity(Assignment assignment) {
        return AssignmentResponse.builder()
            .id(assignment.getId())
            .employeeId(assignment.getEmployeeId())
            .shiftId(assignment.getShiftId())
            .scheduleId(assignment.getScheduleId())
            .build();
    }
}

