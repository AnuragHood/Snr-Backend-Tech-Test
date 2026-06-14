package com.example.scheduling.dto.request;

import com.example.scheduling.domain.ContractType;
import com.example.scheduling.domain.TimeWindow;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Map;

/**
 * Request DTO for creating a new employee.
 *
 * <h3>Example JSON:</h3>
 * <pre>{@code
 * {
 *   "name": "John Doe",
 *   "email": "john.doe@example.com",
 *   "contractType": "FULL_TIME",
 *   "maxWeeklyHours": 40,
 *   "skills": ["FORKLIFT_CERTIFIED", "FIRST_AID"],
 *   "availabilityWindows": {
 *     "MONDAY": [{"startTime": "06:00", "endTime": "22:00"}],
 *     "TUESDAY": [{"startTime": "06:00", "endTime": "22:00"}]
 *   }
 * }
 * }</pre>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateEmployeeRequest {

    /**
     * Full name of the employee.
     */
    @NotBlank(message = "Name is required")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;

    /**
     * Email address (must be unique across all employees).
     */
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid email address")
    private String email;

    /**
     * Contract type (FULL_TIME or PART_TIME).
     */
    @NotNull(message = "Contract type is required")
    private ContractType contractType;

    /**
     * Maximum hours the employee can work per week.
     */
    @Min(value = 1, message = "Max weekly hours must be at least 1")
    @Max(value = 168, message = "Max weekly hours cannot exceed 168")
    private int maxWeeklyHours;

    /**
     * List of skills the employee possesses.
     * Can be empty but not null.
     */
    @NotNull(message = "Skills list is required (can be empty)")
    private List<String> skills;

    /**
     * Availability windows by day of week.
     * If null or empty, employee has no availability.
     */
    private Map<DayOfWeek, List<TimeWindowDto>> availabilityWindows;

    /**
     * Nested DTO for time window in requests.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TimeWindowDto {
        @NotNull(message = "Start time is required")
        private String startTime; // Format: "HH:mm"

        @NotNull(message = "End time is required")
        private String endTime; // Format: "HH:mm"

        /**
         * Converts to domain TimeWindow.
         */
        public TimeWindow toTimeWindow() {
            return TimeWindow.of(startTime, endTime);
        }
    }
}

