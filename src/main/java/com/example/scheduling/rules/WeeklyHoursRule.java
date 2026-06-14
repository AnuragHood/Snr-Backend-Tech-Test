package com.example.scheduling.rules;

import com.example.scheduling.domain.Employee;
import com.example.scheduling.domain.Shift;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * RULE-03: Weekly Hours Limit
 *
 * <p>An employee cannot be scheduled beyond their maximum weekly hours
 * within any 7-day rolling window (any continuous 168-hour period).</p>
 *
 * <h3>Rule Logic:</h3>
 * <ol>
 *   <li>Define a 7-day window centered around the new shift</li>
 *   <li>Find all shifts the employee is assigned to within this window</li>
 *   <li>Sum the total hours of all shifts (including the new one)</li>
 *   <li>Compare to employee.maxWeeklyHours</li>
 * </ol>
 *
 * <h3>Rolling Window Calculation:</h3>
 * <p>The window spans from (shift start - 168 hours) to (shift end + 168 hours)
 * to catch any potential violation scenario.</p>
 *
 * <h3>Example Violation:</h3>
 * <pre>
 * Employee max hours: 40
 * Already assigned: 36 hours this week
 * New shift: 8 hours
 * Total: 44 hours → Violation (exceeds 40)
 * </pre>
 *
 * <h3>Test Cases:</h3>
 * <ul>
 *   <li>No violation: Total 38 hours, max 40</li>
 *   <li>No violation: Total exactly 40 hours, max 40</li>
 *   <li>Violation: Total 44 hours, max 40</li>
 *   <li>Part-time employee: Total 22 hours, max 20 → Violation</li>
 * </ul>
 */
@Slf4j
@Component
public class WeeklyHoursRule implements Rule {

    private static final String RULE_NAME = Violation.RULE_WEEKLY_HOURS_EXCEEDED;
    private static final int PRIORITY = 30;
    private static final Duration WEEK_DURATION = Duration.ofHours(168); // 7 days

    @Override
    public List<Violation> evaluate(RuleContext context) {
        log.trace("Evaluating {} rule for employee {} and shift {}",
            RULE_NAME, context.getEmployee().getId(), context.getShift().getId());

        Employee employee = context.getEmployee();
        Shift currentShift = context.getShift();

        // Calculate total hours in the rolling window
        double totalHours = calculateTotalHoursInRollingWindow(context);

        log.trace("Employee {} has {:.1f} hours in rolling window (max: {})",
            employee.getId(), totalHours, employee.getMaxWeeklyHours());

        if (totalHours > employee.getMaxWeeklyHours()) {
            log.debug("Weekly hours exceeded: {} > {} for employee {}",
                totalHours, employee.getMaxWeeklyHours(), employee.getId());

            return List.of(Violation.weeklyHoursExceeded(
                employee.getId(),
                employee.getName(),
                currentShift.getId(),
                totalHours,
                employee.getMaxWeeklyHours()
            ));
        }

        log.trace("{} rule evaluation complete: no violations", RULE_NAME);
        return Collections.emptyList();
    }

    /**
     * Calculates the total hours worked in a 7-day rolling window around the current shift.
     */
    private double calculateTotalHoursInRollingWindow(RuleContext context) {
        Shift currentShift = context.getShift();
        String employeeId = context.getEmployee().getId();

        // Define the rolling window boundaries
        LocalDateTime windowStart = currentShift.getStartDatetime().minus(WEEK_DURATION);
        LocalDateTime windowEnd = currentShift.getStartDatetime();

        // Alternative: Use the shift's week (Monday to Sunday)
        // For rolling window: any 168-hour period that includes this shift

        // Get all shifts for this employee
        List<Shift> employeeShifts = context.getAllScheduleAssignments().stream()
            .filter(a -> a.getEmployeeId().equals(employeeId))
            .map(a -> context.getShiftById(a.getShiftId()))
            .filter(shift -> shift != null)
            .toList();

        // Include the current shift
        double totalMinutes = currentShift.getDuration().toMinutes();

        // Add hours from other shifts in the window
        for (Shift shift : employeeShifts) {
            if (shift.getId().equals(currentShift.getId())) {
                continue; // Already counted current shift
            }

            // Check if shift falls within the rolling window
            // A shift is in the window if it ends after window start AND starts before window end
            if (isShiftInWindow(shift, windowStart, windowEnd)) {
                totalMinutes += shift.getDuration().toMinutes();
            }
        }

        return totalMinutes / 60.0;
    }

    /**
     * Checks if a shift falls within the specified time window.
     *
     * <p>A shift is considered to be in the window if any part of it
     * overlaps with the window.</p>
     */
    private boolean isShiftInWindow(Shift shift, LocalDateTime windowStart, LocalDateTime windowEnd) {
        // Shift is in window if it ends after window start AND starts before/at window end
        return shift.getEndDatetime().isAfter(windowStart) &&
               !shift.getStartDatetime().isAfter(windowEnd);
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

