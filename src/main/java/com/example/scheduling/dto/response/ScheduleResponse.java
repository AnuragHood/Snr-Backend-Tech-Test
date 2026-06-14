package com.example.scheduling.dto.response;

import com.example.scheduling.domain.Assignment;
import com.example.scheduling.domain.Schedule;
import com.example.scheduling.domain.Shift;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Value;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Response DTO for schedule data with nested shifts and assignments.
 *
 * <h3>Example JSON:</h3>
 * <pre>{@code
 * {
 *   "id": "sch-01",
 *   "name": "Week 14 Schedule",
 *   "startDate": "2026-03-30",
 *   "endDate": "2026-04-05",
 *   "shifts": [
 *     {
 *       "id": "shf-01",
 *       "startDatetime": "2026-03-30T06:00:00",
 *       "endDatetime": "2026-03-30T14:00:00",
 *       "location": "Warehouse A",
 *       "requiredHeadcount": 2,
 *       "requiredSkills": ["FORKLIFT_CERTIFIED"],
 *       "durationMinutes": 480
 *     }
 *   ],
 *   "assignments": [
 *     {
 *       "id": "asg-001",
 *       "employeeId": "emp-02",
 *       "shiftId": "shf-01",
 *       "scheduleId": "sch-01"
 *     }
 *   ]
 * }
 * }</pre>
 */
@Value
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ScheduleResponse {

    String id;
    String name;

    @JsonFormat(pattern = "yyyy-MM-dd")
    LocalDate startDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    LocalDate endDate;

    List<ShiftResponse> shifts;
    List<AssignmentResponse> assignments;

    /**
     * Creates a ScheduleResponse from a Schedule entity with shifts and assignments.
     *
     * @param schedule the schedule entity
     * @param shifts the list of shifts in the schedule
     * @param assignments the list of assignments in the schedule
     * @return the response DTO
     */
    public static ScheduleResponse fromEntity(
            Schedule schedule,
            List<Shift> shifts,
            List<Assignment> assignments) {

        List<ShiftResponse> shiftResponses = shifts == null
            ? Collections.emptyList()
            : shifts.stream()
                .map(ShiftResponse::fromEntity)
                .collect(Collectors.toList());

        List<AssignmentResponse> assignmentResponses = assignments == null
            ? Collections.emptyList()
            : assignments.stream()
                .map(AssignmentResponse::fromEntity)
                .collect(Collectors.toList());

        return ScheduleResponse.builder()
            .id(schedule.getId())
            .name(schedule.getName())
            .startDate(schedule.getStartDate())
            .endDate(schedule.getEndDate())
            .shifts(shiftResponses)
            .assignments(assignmentResponses)
            .build();
    }

    /**
     * Creates a simple ScheduleResponse without nested shifts and assignments.
     *
     * @param schedule the schedule entity
     * @return the response DTO
     */
    public static ScheduleResponse fromEntitySimple(Schedule schedule) {
        return ScheduleResponse.builder()
            .id(schedule.getId())
            .name(schedule.getName())
            .startDate(schedule.getStartDate())
            .endDate(schedule.getEndDate())
            .shifts(Collections.emptyList())
            .assignments(Collections.emptyList())
            .build();
    }
}

