package com.example.scheduling.domain;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Represents a work shift that needs to be covered by employees.
 *
 * <p>A shift has a specific time window, location, required headcount,
 * and may require employees with specific skills.</p>
 *
 * <p>This class enforces validation on all inputs and is immutable
 * after construction.</p>
 */
@Getter
@ToString
public class Shift {

    private final String id;
    private final LocalDateTime startDatetime;
    private final LocalDateTime endDatetime;
    private final String location;
    private final int requiredHeadcount;
    private final List<String> requiredSkills;

    /**
     * Creates a new Shift with full validation.
     *
     * @param id unique identifier (generated if null)
     * @param startDatetime shift start time (required)
     * @param endDatetime shift end time (required, must be after start)
     * @param location physical location (required)
     * @param requiredHeadcount minimum employees needed (must be positive)
     * @param requiredSkills skills required for this shift (can be null/empty)
     * @throws IllegalArgumentException if validation fails
     */
    @Builder
    public Shift(
            String id,
            LocalDateTime startDatetime,
            LocalDateTime endDatetime,
            String location,
            int requiredHeadcount,
            List<String> requiredSkills
    ) {
        // Generate ID if not provided
        this.id = (id == null || id.isBlank()) ? UUID.randomUUID().toString() : id;

        // Validate start datetime
        if (startDatetime == null) {
            throw new IllegalArgumentException("startDatetime must not be null");
        }
        this.startDatetime = startDatetime;

        // Validate end datetime
        if (endDatetime == null) {
            throw new IllegalArgumentException("endDatetime must not be null");
        }
        if (!endDatetime.isAfter(startDatetime)) {
            throw new IllegalArgumentException(
                "endDatetime (" + endDatetime + ") must be after startDatetime (" + startDatetime + ")"
            );
        }
        this.endDatetime = endDatetime;

        // Validate location
        if (location == null || location.isBlank()) {
            throw new IllegalArgumentException("location must not be null or blank");
        }
        this.location = location.trim();

        // Validate required headcount
        if (requiredHeadcount <= 0) {
            throw new IllegalArgumentException("requiredHeadcount must be positive: " + requiredHeadcount);
        }
        this.requiredHeadcount = requiredHeadcount;

        // Defensive copy of required skills
        this.requiredSkills = requiredSkills == null
            ? Collections.emptyList()
            : List.copyOf(requiredSkills);
    }

    /**
     * Calculates the duration of this shift.
     *
     * @return the duration between start and end times
     */
    public Duration getDuration() {
        return Duration.between(startDatetime, endDatetime);
    }

    /**
     * Gets the duration of this shift in hours.
     *
     * @return the duration in hours (as a decimal)
     */
    public double getDurationInHours() {
        return getDuration().toMinutes() / 60.0;
    }

    /**
     * Gets the day of week when this shift starts.
     *
     * @return the day of week
     */
    public DayOfWeek getDayOfWeek() {
        return startDatetime.getDayOfWeek();
    }

    /**
     * Checks if this shift overlaps in time with another shift.
     *
     * <p>Two shifts overlap if one starts before the other ends
     * and ends after the other starts.</p>
     *
     * @param other the other shift to compare
     * @return true if the shifts overlap
     */
    public boolean overlapsWith(Shift other) {
        if (other == null) {
            return false;
        }

        // Shifts overlap if: start1 < end2 AND end1 > start2
        return startDatetime.isBefore(other.endDatetime)
            && endDatetime.isAfter(other.startDatetime);
    }

    /**
     * Checks if this shift requires any specific skills.
     *
     * @return true if the shift has required skills
     */
    public boolean hasRequiredSkills() {
        return !requiredSkills.isEmpty();
    }

    /**
     * Checks if the given employee has all the skills required for this shift.
     *
     * @param employee the employee to check
     * @return true if the employee has all required skills
     */
    public boolean employeeHasRequiredSkills(Employee employee) {
        if (employee == null) {
            return false;
        }
        return employee.hasAllSkills(requiredSkills);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Shift shift = (Shift) o;
        return Objects.equals(id, shift.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}

