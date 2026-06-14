package com.example.scheduling.domain;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

import java.time.LocalDate;
import java.time.Period;
import java.util.*;

/**
 * Represents a schedule that organizes shifts over a date range.
 *
 * <p>A schedule contains a collection of shifts and serves as a container
 * for managing shift assignments within a specific time period.</p>
 *
 * <p>This class enforces validation on all inputs and is immutable
 * after construction.</p>
 */
@Getter
@ToString
public class Schedule {

    private final String id;
    private final String name;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final List<String> shiftIds;

    /**
     * Creates a new Schedule with full validation.
     *
     * @param id unique identifier (generated if null)
     * @param name schedule name (required)
     * @param startDate schedule start date (required)
     * @param endDate schedule end date (required, must be on or after start)
     * @param shiftIds list of shift IDs in this schedule (can be null/empty)
     * @throws IllegalArgumentException if validation fails
     */
    @Builder
    public Schedule(
            String id,
            String name,
            LocalDate startDate,
            LocalDate endDate,
            List<String> shiftIds
    ) {
        // Generate ID if not provided
        this.id = (id == null || id.isBlank()) ? UUID.randomUUID().toString() : id;

        // Validate name
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be null or blank");
        }
        this.name = name.trim();

        // Validate start date
        if (startDate == null) {
            throw new IllegalArgumentException("startDate must not be null");
        }
        this.startDate = startDate;

        // Validate end date
        if (endDate == null) {
            throw new IllegalArgumentException("endDate must not be null");
        }
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException(
                "endDate (" + endDate + ") must be on or after startDate (" + startDate + ")"
            );
        }
        this.endDate = endDate;

        // Defensive copy of shift IDs
        this.shiftIds = shiftIds == null
            ? Collections.emptyList()
            : List.copyOf(shiftIds);
    }

    /**
     * Checks if a given date falls within this schedule's date range (inclusive).
     *
     * @param date the date to check
     * @return true if the date is within the schedule
     */
    public boolean containsDate(LocalDate date) {
        if (date == null) {
            return false;
        }
        return !date.isBefore(startDate) && !date.isAfter(endDate);
    }

    /**
     * Gets the duration of this schedule as a Period.
     *
     * @return the period between start and end dates
     */
    public Period getDuration() {
        return Period.between(startDate, endDate);
    }

    /**
     * Gets the number of days in this schedule (inclusive).
     *
     * @return the number of days
     */
    public long getDurationInDays() {
        return startDate.until(endDate).getDays() + 1;
    }

    /**
     * Checks if this schedule contains a specific shift.
     *
     * @param shiftId the shift ID to check
     * @return true if the shift is in this schedule
     */
    public boolean containsShift(String shiftId) {
        if (shiftId == null || shiftId.isBlank()) {
            return false;
        }
        return shiftIds.contains(shiftId);
    }

    /**
     * Creates a new Schedule with an additional shift ID.
     *
     * <p>Since Schedule is immutable, this returns a new instance.</p>
     *
     * @param shiftId the shift ID to add
     * @return a new Schedule with the added shift
     */
    public Schedule withShift(String shiftId) {
        if (shiftId == null || shiftId.isBlank()) {
            return this;
        }
        if (shiftIds.contains(shiftId)) {
            return this; // Already contains the shift
        }

        List<String> newShiftIds = new ArrayList<>(shiftIds);
        newShiftIds.add(shiftId);

        return Schedule.builder()
            .id(this.id)
            .name(this.name)
            .startDate(this.startDate)
            .endDate(this.endDate)
            .shiftIds(newShiftIds)
            .build();
    }

    /**
     * Creates a new Schedule without a specific shift ID.
     *
     * <p>Since Schedule is immutable, this returns a new instance.</p>
     *
     * @param shiftId the shift ID to remove
     * @return a new Schedule without the specified shift
     */
    public Schedule withoutShift(String shiftId) {
        if (shiftId == null || shiftId.isBlank() || !shiftIds.contains(shiftId)) {
            return this;
        }

        List<String> newShiftIds = new ArrayList<>(shiftIds);
        newShiftIds.remove(shiftId);

        return Schedule.builder()
            .id(this.id)
            .name(this.name)
            .startDate(this.startDate)
            .endDate(this.endDate)
            .shiftIds(newShiftIds)
            .build();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Schedule schedule = (Schedule) o;
        return Objects.equals(id, schedule.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}

