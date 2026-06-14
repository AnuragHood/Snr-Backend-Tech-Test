package com.example.scheduling.dto.response;

import com.example.scheduling.domain.ContractType;
import com.example.scheduling.domain.Employee;
import com.example.scheduling.domain.TimeWindow;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Value;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Response DTO for employee data.
 *
 * <h3>Example JSON:</h3>
 * <pre>{@code
 * {
 *   "id": "emp-01",
 *   "name": "Alice Johnson",
 *   "email": "alice.johnson@example.com",
 *   "contractType": "FULL_TIME",
 *   "maxWeeklyHours": 40,
 *   "skills": ["SUPERVISOR", "FIRST_AID"],
 *   "availabilityWindows": {
 *     "MONDAY": [{"startTime": "06:00", "endTime": "22:00"}],
 *     "TUESDAY": [{"startTime": "06:00", "endTime": "22:00"}]
 *   }
 * }
 * }</pre>
 */
@Value
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class EmployeeResponse {

    String id;
    String name;
    String email;
    ContractType contractType;
    int maxWeeklyHours;
    List<String> skills;
    Map<DayOfWeek, List<TimeWindowResponse>> availabilityWindows;

    /**
     * Creates an EmployeeResponse from an Employee entity.
     *
     * @param employee the employee entity
     * @return the response DTO
     */
    public static EmployeeResponse fromEntity(Employee employee) {
        return EmployeeResponse.builder()
            .id(employee.getId())
            .name(employee.getName())
            .email(employee.getEmail())
            .contractType(employee.getContractType())
            .maxWeeklyHours(employee.getMaxWeeklyHours())
            .skills(employee.getSkills())
            .availabilityWindows(convertAvailability(employee.getAvailabilityWindows()))
            .build();
    }

    private static Map<DayOfWeek, List<TimeWindowResponse>> convertAvailability(
            Map<DayOfWeek, List<TimeWindow>> windows) {
        if (windows == null || windows.isEmpty()) {
            return null;
        }
        return windows.entrySet().stream()
            .collect(Collectors.toMap(
                Map.Entry::getKey,
                e -> e.getValue().stream()
                    .map(TimeWindowResponse::fromTimeWindow)
                    .collect(Collectors.toList())
            ));
    }

    /**
     * Nested response for time windows.
     */
    @Value
    @Builder
    public static class TimeWindowResponse {
        String startTime;
        String endTime;

        public static TimeWindowResponse fromTimeWindow(TimeWindow window) {
            return TimeWindowResponse.builder()
                .startTime(window.startTime().toString())
                .endTime(window.endTime().toString())
                .build();
        }
    }
}

