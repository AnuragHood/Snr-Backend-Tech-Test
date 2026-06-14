package com.example.scheduling.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for assigning an employee to a shift.
 *
 * <h3>Example JSON:</h3>
 * <pre>{@code
 * {
 *   "employeeId": "emp-01",
 *   "shiftId": "shf-01"
 * }
 * }</pre>
 *
 * <p>Used with POST /schedules/{id}/assign endpoint.</p>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignmentRequest {

    /**
     * ID of the employee to assign.
     */
    @NotBlank(message = "Employee ID is required")
    private String employeeId;

    /**
     * ID of the shift to assign the employee to.
     */
    @NotBlank(message = "Shift ID is required")
    private String shiftId;
}

