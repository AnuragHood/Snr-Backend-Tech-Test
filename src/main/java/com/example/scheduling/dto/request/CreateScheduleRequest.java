package com.example.scheduling.dto.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/**
 * Request DTO for creating a new schedule.
 *
 * <h3>Example JSON:</h3>
 * <pre>{@code
 * {
 *   "name": "Week 14 Schedule",
 *   "startDate": "2026-03-30",
 *   "endDate": "2026-04-05",
 *   "shiftIds": ["shf-01", "shf-02", "shf-03"]
 * }
 * }</pre>
 *
 * <h3>Validation Rules:</h3>
 * <ul>
 *   <li>name must not be blank</li>
 *   <li>startDate must not be null</li>
 *   <li>endDate must be on or after startDate</li>
 *   <li>shiftIds is optional (can be null or empty)</li>
 * </ul>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateScheduleRequest {

    /**
     * Name of the schedule (e.g., "Week 14 Schedule").
     */
    @NotBlank(message = "Name is required")
    @Size(max = 200, message = "Name cannot exceed 200 characters")
    private String name;

    /**
     * Start date of the schedule period (ISO-8601 format).
     */
    @NotNull(message = "Start date is required")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    /**
     * End date of the schedule period (ISO-8601 format).
     * Must be on or after startDate.
     */
    @NotNull(message = "End date is required")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    /**
     * Optional list of shift IDs to include in this schedule.
     * Can be null or empty; shifts can be added later.
     */
    private List<String> shiftIds;

    /**
     * Validates that endDate is on or after startDate.
     *
     * @return true if the date range is valid
     */
    @AssertTrue(message = "End date must be on or after start date")
    public boolean isValidDateRange() {
        if (startDate == null || endDate == null) {
            return true; // Let @NotNull handle null validation
        }
        return !endDate.isBefore(startDate);
    }
}

