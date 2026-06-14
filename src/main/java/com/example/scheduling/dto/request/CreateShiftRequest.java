package com.example.scheduling.dto.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Request DTO for creating a new shift.
 *
 * <h3>Example JSON:</h3>
 * <pre>{@code
 * {
 *   "startDatetime": "2026-03-30T06:00:00",
 *   "endDatetime": "2026-03-30T14:00:00",
 *   "location": "Warehouse A",
 *   "requiredHeadcount": 2,
 *   "requiredSkills": ["FORKLIFT_CERTIFIED"]
 * }
 * }</pre>
 *
 * <h3>Validation Rules:</h3>
 * <ul>
 *   <li>startDatetime must not be null</li>
 *   <li>endDatetime must be after startDatetime</li>
 *   <li>location must not be blank</li>
 *   <li>requiredHeadcount must be at least 1</li>
 * </ul>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateShiftRequest {

    /**
     * Start date and time of the shift (ISO-8601 format).
     */
    @NotNull(message = "Start datetime is required")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime startDatetime;

    /**
     * End date and time of the shift (ISO-8601 format).
     * Must be after startDatetime.
     */
    @NotNull(message = "End datetime is required")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime endDatetime;

    /**
     * Physical location where the shift takes place.
     */
    @NotBlank(message = "Location is required")
    @Size(max = 200, message = "Location cannot exceed 200 characters")
    private String location;

    /**
     * Minimum number of employees required for this shift.
     */
    @Min(value = 1, message = "Required headcount must be at least 1")
    private int requiredHeadcount;

    /**
     * Skills required for employees assigned to this shift.
     * Can be empty (any employee qualifies) but not null.
     */
    @NotNull(message = "Required skills list is required (can be empty)")
    private List<String> requiredSkills;

    /**
     * Validates that endDatetime is after startDatetime.
     *
     * @return true if the date range is valid
     */
    @AssertTrue(message = "End datetime must be after start datetime")
    public boolean isValidDateRange() {
        if (startDatetime == null || endDatetime == null) {
            return true; // Let @NotNull handle null validation
        }
        return endDatetime.isAfter(startDatetime);
    }
}

