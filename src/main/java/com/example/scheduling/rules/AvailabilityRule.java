package com.example.scheduling.rules;

import com.example.scheduling.domain.Employee;
import com.example.scheduling.domain.Shift;
import com.example.scheduling.domain.TimeWindow;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * RULE-06: Availability Matching
 *
 * <p>An employee can only be assigned to a shift if the shift's time window falls
 * entirely within the employee's availability windows for that day.</p>
 *
 * <h3>Rule Logic:</h3>
 * <ol>
 *   <li>Get the shift's day of week</li>
 *   <li>Get the employee's availability windows for that day</li>
 *   <li>If no availability for that day → violation</li>
 *   <li>Check if shift's time range fits within any availability window</li>
 *   <li>The ENTIRE shift must be within the window</li>
 * </ol>
 *
 * <h3>Special Cases:</h3>
 * <ul>
 *   <li>Overnight shifts: Each day's portion is checked against that day's availability</li>
 *   <li>Multiple availability windows: Shift must fit entirely within ONE window</li>
 * </ul>
 *
 * <h3>Example Violation:</h3>
 * <pre>
 * Employee availability: Mon-Fri 06:00-22:00
 * Shift: Saturday 08:00-16:00
 * → Violation: Not available on Saturday
 *
 * Employee availability: Mon-Fri 08:00-17:00
 * Shift: Monday 06:00-14:00
 * → Violation: Shift starts before availability (06:00 < 08:00)
 * </pre>
 *
 * <h3>Test Cases:</h3>
 * <ul>
 *   <li>No violation: Shift within availability window</li>
 *   <li>Violation: Shift on unavailable day</li>
 *   <li>Violation: Shift starts before availability</li>
 *   <li>Violation: Shift ends after availability</li>
 * </ul>
 */
@Slf4j
@Component
public class AvailabilityRule implements Rule {

    private static final String RULE_NAME = Violation.RULE_AVAILABILITY_VIOLATION;
    private static final int PRIORITY = 15;

    @Override
    public List<Violation> evaluate(RuleContext context) {
        log.trace("Evaluating {} rule for employee {} and shift {}",
            RULE_NAME, context.getEmployee().getId(), context.getShift().getId());

        Employee employee = context.getEmployee();
        Shift shift = context.getShift();

        // Check if the shift spans multiple days
        if (isOvernightShift(shift)) {
            return evaluateOvernightShift(context);
        }

        // Single-day shift evaluation
        return evaluateSingleDayShift(context);
    }

    /**
     * Evaluates a single-day shift against employee availability.
     */
    private List<Violation> evaluateSingleDayShift(RuleContext context) {
        Employee employee = context.getEmployee();
        Shift shift = context.getShift();

        DayOfWeek dayOfWeek = shift.getDayOfWeek();
        List<TimeWindow> availabilityWindows = employee.getAvailabilityWindows().get(dayOfWeek);

        // Check if employee has any availability on this day
        if (availabilityWindows == null || availabilityWindows.isEmpty()) {
            log.debug("Employee {} has no availability on {}",
                employee.getId(), dayOfWeek);

            return List.of(createViolation(employee, shift,
                "is not available on " + formatDayOfWeek(dayOfWeek)));
        }

        LocalTime shiftStart = shift.getStartDatetime().toLocalTime();
        LocalTime shiftEnd = shift.getEndDatetime().toLocalTime();

        // Check if shift fits within any availability window
        boolean isAvailable = availabilityWindows.stream()
            .anyMatch(window -> window.containsRange(shiftStart, shiftEnd));

        if (!isAvailable) {
            log.debug("Employee {} shift {} is outside availability on {}",
                employee.getId(), shift.getId(), dayOfWeek);

            return List.of(createViolation(employee, shift,
                String.format("is not available on %s from %s to %s",
                    formatDayOfWeek(dayOfWeek), shiftStart, shiftEnd)));
        }

        log.trace("{} rule evaluation complete: no violations", RULE_NAME);
        return Collections.emptyList();
    }

    /**
     * Evaluates an overnight shift that spans two days.
     */
    private List<Violation> evaluateOvernightShift(RuleContext context) {
        Employee employee = context.getEmployee();
        Shift shift = context.getShift();

        LocalDateTime shiftStart = shift.getStartDatetime();
        LocalDateTime shiftEnd = shift.getEndDatetime();

        // Check day 1 (from shift start to midnight)
        DayOfWeek day1 = shiftStart.getDayOfWeek();
        List<TimeWindow> day1Windows = employee.getAvailabilityWindows().get(day1);

        if (day1Windows == null || day1Windows.isEmpty()) {
            return List.of(createViolation(employee, shift,
                "is not available on " + formatDayOfWeek(day1)));
        }

        LocalTime day1Start = shiftStart.toLocalTime();
        LocalTime day1End = LocalTime.MAX; // To end of day

        boolean availableDay1 = day1Windows.stream()
            .anyMatch(window -> !day1Start.isBefore(window.startTime()));

        if (!availableDay1) {
            return List.of(createViolation(employee, shift,
                String.format("is not available on %s from %s",
                    formatDayOfWeek(day1), day1Start)));
        }

        // Check day 2 (from midnight to shift end)
        DayOfWeek day2 = shiftEnd.getDayOfWeek();
        List<TimeWindow> day2Windows = employee.getAvailabilityWindows().get(day2);

        if (day2Windows == null || day2Windows.isEmpty()) {
            return List.of(createViolation(employee, shift,
                "is not available on " + formatDayOfWeek(day2)));
        }

        LocalTime day2Start = LocalTime.MIN;
        LocalTime day2End = shiftEnd.toLocalTime();

        boolean availableDay2 = day2Windows.stream()
            .anyMatch(window -> !day2End.isAfter(window.endTime()));

        if (!availableDay2) {
            return List.of(createViolation(employee, shift,
                String.format("is not available on %s until %s",
                    formatDayOfWeek(day2), day2End)));
        }

        log.trace("{} rule evaluation complete: no violations for overnight shift", RULE_NAME);
        return Collections.emptyList();
    }

    /**
     * Checks if a shift spans multiple days (overnight).
     */
    private boolean isOvernightShift(Shift shift) {
        return !shift.getStartDatetime().toLocalDate()
            .equals(shift.getEndDatetime().toLocalDate());
    }

    /**
     * Creates an availability violation.
     */
    private Violation createViolation(Employee employee, Shift shift, String reason) {
        return Violation.availabilityViolation(
            employee.getId(),
            employee.getName(),
            shift.getId(),
            reason
        );
    }

    /**
     * Formats a day of week for display.
     */
    private String formatDayOfWeek(DayOfWeek day) {
        return day.getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    }

    @Override
    public String getRuleName() {
        return RULE_NAME;
    }

    @Override
    public int getPriority() {
        return PRIORITY;
    }
}

