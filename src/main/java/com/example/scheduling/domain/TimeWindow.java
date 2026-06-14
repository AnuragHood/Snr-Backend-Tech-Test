package com.example.scheduling.domain;

import java.time.LocalTime;
import java.util.Objects;

/**
 * Represents a time window during which an employee is available.
 *
 * <p>This value object defines a start and end time for availability,
 * without being tied to a specific date. It is used in conjunction with
 * a day of week to define weekly availability patterns.</p>
 *
 * <p>This class supports both regular time windows (e.g., 08:00-17:00)
 * and overnight time windows (e.g., 22:00-06:00 where work continues past midnight).</p>
 *
 * <p>This class is immutable and thread-safe.</p>
 */
public record TimeWindow(LocalTime startTime, LocalTime endTime) {

    /**
     * Creates a new TimeWindow with validation.
     *
     * <p>Note: For overnight windows (e.g., 22:00-06:00), endTime may be
     * before startTime, representing a shift that spans midnight.</p>
     *
     * @param startTime the start time of the window (not null)
     * @param endTime the end time of the window (not null)
     * @throws IllegalArgumentException if validation fails
     */
    public TimeWindow {
        Objects.requireNonNull(startTime, "startTime must not be null");
        Objects.requireNonNull(endTime, "endTime must not be null");

        // Allow overnight windows (e.g., 22:00-06:00) - endTime can be before startTime
        // Only reject if they are exactly equal
        if (startTime.equals(endTime)) {
            throw new IllegalArgumentException(
                "endTime (" + endTime + ") must not equal startTime (" + startTime + ")"
            );
        }
    }

    /**
     * Checks if this is an overnight time window (spans midnight).
     *
     * @return true if the window spans midnight (endTime is before startTime)
     */
    public boolean isOvernight() {
        return endTime.isBefore(startTime) || endTime.equals(LocalTime.MIDNIGHT);
    }

    /**
     * Creates a TimeWindow from string representations.
     *
     * @param startTime the start time in HH:mm format
     * @param endTime the end time in HH:mm format
     * @return a new TimeWindow instance
     */
    public static TimeWindow of(String startTime, String endTime) {
        return new TimeWindow(
            LocalTime.parse(startTime),
            LocalTime.parse(endTime)
        );
    }

    /**
     * Creates a TimeWindow from LocalTime instances.
     *
     * @param startTime the start time
     * @param endTime the end time
     * @return a new TimeWindow instance
     */
    public static TimeWindow of(LocalTime startTime, LocalTime endTime) {
        return new TimeWindow(startTime, endTime);
    }

    /**
     * Checks if a given time falls within this time window (inclusive of start, exclusive of end).
     *
     * <p>Handles overnight windows correctly: for a window like 22:00-06:00,
     * 23:00 would be contained but 12:00 would not.</p>
     *
     * @param time the time to check
     * @return true if the time is within this window
     */
    public boolean contains(LocalTime time) {
        Objects.requireNonNull(time, "time must not be null");

        if (isOvernight()) {
            // For overnight windows (e.g., 22:00-06:00):
            // Time is contained if it's >= startTime OR < endTime
            return !time.isBefore(startTime) || time.isBefore(endTime);
        }

        // Normal window: time must be >= start AND < end
        return !time.isBefore(startTime) && time.isBefore(endTime);
    }

    /**
     * Checks if a given time range falls entirely within this time window.
     *
     * <p>For overnight windows, handles ranges that span midnight properly.</p>
     *
     * @param rangeStart the start of the range to check
     * @param rangeEnd the end of the range to check
     * @return true if the entire range is within this window
     */
    public boolean containsRange(LocalTime rangeStart, LocalTime rangeEnd) {
        Objects.requireNonNull(rangeStart, "rangeStart must not be null");
        Objects.requireNonNull(rangeEnd, "rangeEnd must not be null");

        if (isOvernight()) {
            // For overnight availability windows (e.g., employee available 22:00-06:00):
            // Check if the range fits within the overnight window
            boolean rangeIsOvernight = rangeEnd.isBefore(rangeStart) || rangeEnd.equals(rangeStart);

            if (rangeIsOvernight) {
                // Both window and range span midnight
                return !rangeStart.isBefore(startTime) && !rangeEnd.isAfter(endTime);
            } else {
                // Range doesn't span midnight but window does
                // Range must be either entirely in the evening part OR entirely in the morning part
                boolean inEveningPart = !rangeStart.isBefore(startTime) && !rangeEnd.isBefore(startTime);
                boolean inMorningPart = rangeStart.isBefore(endTime) && !rangeEnd.isAfter(endTime);
                return inEveningPart || inMorningPart;
            }
        }

        // Normal window: range must fit entirely within
        return !rangeStart.isBefore(startTime) && !rangeEnd.isAfter(endTime);
    }

    /**
     * Checks if this time window covers a shift starting at the given time.
     * This is specifically for checking if the START of a shift is within availability.
     *
     * @param shiftStart the start time of the shift
     * @return true if the shift start is covered by this availability window
     */
    public boolean coversShiftStart(LocalTime shiftStart) {
        Objects.requireNonNull(shiftStart, "shiftStart must not be null");

        if (isOvernight()) {
            // For overnight windows, start must be >= window start (evening) or < window end (morning)
            return !shiftStart.isBefore(startTime) || shiftStart.isBefore(endTime);
        }

        return !shiftStart.isBefore(startTime) && shiftStart.isBefore(endTime);
    }

    /**
     * Checks if this time window covers until at least the given end time.
     * This is specifically for checking if the END of a shift is within availability.
     *
     * @param shiftEnd the end time of the shift
     * @return true if availability extends to cover the shift end
     */
    public boolean coversShiftEnd(LocalTime shiftEnd) {
        Objects.requireNonNull(shiftEnd, "shiftEnd must not be null");

        if (isOvernight()) {
            // For overnight windows, end must be within the morning portion
            return !shiftEnd.isAfter(endTime);
        }

        return !shiftEnd.isAfter(endTime);
    }

    /**
     * Checks if this time window overlaps with another time window.
     *
     * @param other the other time window to check
     * @return true if the windows overlap
     */
    public boolean overlaps(TimeWindow other) {
        Objects.requireNonNull(other, "other TimeWindow must not be null");

        // Handle overnight windows
        if (isOvernight() || other.isOvernight()) {
            // For overnight windows, they overlap if either contains part of the other
            return this.contains(other.startTime) || this.contains(other.endTime) ||
                   other.contains(this.startTime) || other.contains(this.endTime);
        }

        // Normal case: Two windows overlap if one starts before the other ends and ends after the other starts
        return startTime.isBefore(other.endTime) && endTime.isAfter(other.startTime);
    }

    @Override
    public String toString() {
        return startTime + "-" + endTime;
    }
}

