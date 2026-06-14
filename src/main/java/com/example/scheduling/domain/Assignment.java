package com.example.scheduling.domain;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

import java.util.Objects;
import java.util.UUID;

/**
 * Represents an assignment of an employee to a specific shift within a schedule.
 *
 * <p>An assignment links an employee to a shift and is always associated with
 * a parent schedule. The combination of employeeId, shiftId, and scheduleId
 * forms a natural composite key.</p>
 *
 * <p>This class is immutable after construction.</p>
 */
@Getter
@ToString
public class Assignment {

    private final String id;
    private final String employeeId;
    private final String shiftId;
    private final String scheduleId;

    /**
     * Creates a new Assignment with full validation.
     *
     * @param id unique identifier (generated if null)
     * @param employeeId the assigned employee's ID (required)
     * @param shiftId the shift's ID (required)
     * @param scheduleId the parent schedule's ID (required)
     * @throws IllegalArgumentException if validation fails
     */
    @Builder
    public Assignment(
            String id,
            String employeeId,
            String shiftId,
            String scheduleId
    ) {
        // Generate ID if not provided
        this.id = (id == null || id.isBlank()) ? UUID.randomUUID().toString() : id;

        // Validate employee ID
        if (employeeId == null || employeeId.isBlank()) {
            throw new IllegalArgumentException("employeeId must not be null or blank");
        }
        this.employeeId = employeeId.trim();

        // Validate shift ID
        if (shiftId == null || shiftId.isBlank()) {
            throw new IllegalArgumentException("shiftId must not be null or blank");
        }
        this.shiftId = shiftId.trim();

        // Validate schedule ID
        if (scheduleId == null || scheduleId.isBlank()) {
            throw new IllegalArgumentException("scheduleId must not be null or blank");
        }
        this.scheduleId = scheduleId.trim();
    }

    /**
     * Creates an assignment using the composite key (employeeId + shiftId + scheduleId).
     *
     * @param employeeId the employee ID
     * @param shiftId the shift ID
     * @param scheduleId the schedule ID
     * @return a new Assignment instance
     */
    public static Assignment of(String employeeId, String shiftId, String scheduleId) {
        return Assignment.builder()
            .employeeId(employeeId)
            .shiftId(shiftId)
            .scheduleId(scheduleId)
            .build();
    }

    /**
     * Generates a composite key from the assignment's component IDs.
     *
     * <p>This can be used for indexing or quick lookups.</p>
     *
     * @return a composite key string
     */
    public String getCompositeKey() {
        return employeeId + ":" + shiftId + ":" + scheduleId;
    }

    /**
     * Generates a composite key from component IDs.
     *
     * @param employeeId the employee ID
     * @param shiftId the shift ID
     * @param scheduleId the schedule ID
     * @return a composite key string
     */
    public static String compositeKey(String employeeId, String shiftId, String scheduleId) {
        return employeeId + ":" + shiftId + ":" + scheduleId;
    }

    /**
     * Checks if this assignment is for a specific employee.
     *
     * @param employeeId the employee ID to check
     * @return true if this assignment is for the given employee
     */
    public boolean isForEmployee(String employeeId) {
        return this.employeeId.equals(employeeId);
    }

    /**
     * Checks if this assignment is for a specific shift.
     *
     * @param shiftId the shift ID to check
     * @return true if this assignment is for the given shift
     */
    public boolean isForShift(String shiftId) {
        return this.shiftId.equals(shiftId);
    }

    /**
     * Checks if this assignment belongs to a specific schedule.
     *
     * @param scheduleId the schedule ID to check
     * @return true if this assignment belongs to the given schedule
     */
    public boolean belongsToSchedule(String scheduleId) {
        return this.scheduleId.equals(scheduleId);
    }

    /**
     * Equality is based on the composite key (employeeId + shiftId + scheduleId).
     *
     * <p>This means two assignments are equal if they assign the same employee
     * to the same shift within the same schedule, regardless of their generated IDs.</p>
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Assignment that = (Assignment) o;
        return Objects.equals(employeeId, that.employeeId)
            && Objects.equals(shiftId, that.shiftId)
            && Objects.equals(scheduleId, that.scheduleId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(employeeId, shiftId, scheduleId);
    }
}

