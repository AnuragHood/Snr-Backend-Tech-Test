package com.example.scheduling.rules;

import com.example.scheduling.domain.Shift;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * RULE-02: Minimum Rest Period
 *
 * <p>An employee must have at least 11 hours of rest between the end of one shift
 * and the start of the next. This rule ensures compliance with labor regulations
 * and prevents employee fatigue.</p>
 *
 * <h3>Rule Logic:</h3>
 * <ol>
 *   <li>Get all shifts the employee is assigned to (sorted by start time)</li>
 *   <li>For each adjacent pair of shifts, calculate the gap</li>
 *   <li>Gap = next shift start time - previous shift end time</li>
 *   <li>If gap is less than 11 hours, create a violation</li>
 * </ol>
 *
 * <h3>Example Violation:</h3>
 * <pre>
 * Shift A: Mon 14:00 - 22:00 (ends 22:00)
 * Shift B: Tue 06:00 - 14:00 (starts 06:00)
 * Gap = 8 hours (less than 11) → Violation
 * </pre>
 *
 * <h3>Test Cases:</h3>
 * <ul>
 *   <li>No violation: 12 hours between shifts</li>
 *   <li>No violation: Exactly 11 hours between shifts</li>
 *   <li>Violation: 8 hours between shifts</li>
 *   <li>Violation: 10 hours 59 minutes between shifts</li>
 * </ul>
 */
@Slf4j
@Component
public class RestPeriodRule implements Rule {

    private static final String RULE_NAME = Violation.RULE_REST_VIOLATION;
    private static final int PRIORITY = 20;
    private static final Duration MINIMUM_REST = Duration.ofHours(11);

    @Override
    public List<Violation> evaluate(RuleContext context) {
        log.trace("Evaluating {} rule for employee {} and shift {}",
            RULE_NAME, context.getEmployee().getId(), context.getShift().getId());

        Shift currentShift = context.getShift();
        List<Shift> allEmployeeShifts = getAllEmployeeShiftsIncludingCurrent(context);

        if (allEmployeeShifts.size() <= 1) {
            log.trace("Employee has only one shift, no rest period check needed");
            return Collections.emptyList();
        }

        // Sort shifts by start time
        List<Shift> sortedShifts = allEmployeeShifts.stream()
            .sorted(Comparator.comparing(Shift::getStartDatetime))
            .toList();

        List<Violation> violations = new ArrayList<>();

        // Find violations involving the current shift
        for (int i = 0; i < sortedShifts.size() - 1; i++) {
            Shift earlierShift = sortedShifts.get(i);
            Shift laterShift = sortedShifts.get(i + 1);

            // Only report violations that involve the current shift
            if (!earlierShift.getId().equals(currentShift.getId()) &&
                !laterShift.getId().equals(currentShift.getId())) {
                continue;
            }

            Duration restPeriod = calculateRestPeriod(earlierShift, laterShift);

            if (restPeriod.compareTo(MINIMUM_REST) < 0) {
                double restHours = restPeriod.toMinutes() / 60.0;

                log.debug("Rest violation: {} hours between shift {} and {}",
                    restHours, earlierShift.getId(), laterShift.getId());

                violations.add(Violation.restViolation(
                    context.getEmployee().getId(),
                    context.getEmployee().getName(),
                    earlierShift.getId(),
                    laterShift.getId(),
                    restHours
                ));
            }
        }

        log.trace("{} rule evaluation complete: {} violation(s)", RULE_NAME, violations.size());
        return violations;
    }

    /**
     * Gets all shifts the employee is assigned to, including the current one.
     */
    private List<Shift> getAllEmployeeShiftsIncludingCurrent(RuleContext context) {
        String employeeId = context.getEmployee().getId();
        Shift currentShift = context.getShift();

        List<Shift> shifts = new ArrayList<>();
        shifts.add(currentShift);

        context.getAllScheduleAssignments().stream()
            .filter(a -> a.getEmployeeId().equals(employeeId))
            .filter(a -> !a.getShiftId().equals(currentShift.getId()))
            .map(a -> context.getShiftById(a.getShiftId()))
            .filter(shift -> shift != null)
            .forEach(shifts::add);

        return shifts;
    }

    /**
     * Calculates the rest period between two shifts.
     *
     * @param earlierShift the shift that ends first
     * @param laterShift the shift that starts later
     * @return the duration of rest between shifts
     */
    private Duration calculateRestPeriod(Shift earlierShift, Shift laterShift) {
        LocalDateTime earlierEnd = earlierShift.getEndDatetime();
        LocalDateTime laterStart = laterShift.getStartDatetime();

        return Duration.between(earlierEnd, laterStart);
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

