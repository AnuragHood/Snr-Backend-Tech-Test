package com.example.scheduling.rules;

import com.example.scheduling.domain.Shift;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * RULE-01: No Overlapping Shifts
 *
 * <p>An employee cannot be assigned to two shifts whose times overlap.
 * This rule prevents scheduling conflicts where an employee would need
 * to be in two places at once.</p>
 *
 * <h3>Rule Logic:</h3>
 * <ol>
 *   <li>Get all OTHER shifts the employee is assigned to (exclude current)</li>
 *   <li>For each other shift, check if it overlaps with the new shift</li>
 *   <li>Two shifts overlap if one starts before the other ends AND ends after the other starts</li>
 * </ol>
 *
 * <h3>Example Violation:</h3>
 * <pre>
 * Shift A: 06:00 - 14:00
 * Shift B: 08:00 - 16:00
 * These overlap from 08:00 to 14:00
 * </pre>
 *
 * <h3>Test Cases:</h3>
 * <ul>
 *   <li>No violation: Shifts are sequential (06:00-14:00 and 14:00-22:00)</li>
 *   <li>Violation: Shifts overlap (06:00-14:00 and 08:00-16:00)</li>
 *   <li>Violation: One shift contained in another (08:00-12:00 inside 06:00-14:00)</li>
 * </ul>
 *
 * @see Shift#overlapsWith(Shift)
 */
@Slf4j
@Component
public class OverlapRule implements Rule {

    private static final String RULE_NAME = Violation.RULE_OVERLAP;
    private static final int PRIORITY = 10; // High priority - check early

    @Override
    public List<Violation> evaluate(RuleContext context) {
        log.trace("Evaluating {} rule for employee {} and shift {}",
            RULE_NAME, context.getEmployee().getId(), context.getShift().getId());

        Shift currentShift = context.getShift();
        List<Shift> employeeShifts = getOtherEmployeeShifts(context);

        if (employeeShifts.isEmpty()) {
            log.trace("No other shifts found for employee, no overlap possible");
            return Collections.emptyList();
        }

        List<Violation> violations = new ArrayList<>();

        for (Shift otherShift : employeeShifts) {
            if (currentShift.overlapsWith(otherShift)) {
                log.debug("Overlap detected between shifts {} and {}",
                    currentShift.getId(), otherShift.getId());

                violations.add(Violation.overlap(
                    context.getEmployee().getId(),
                    context.getEmployee().getName(),
                    currentShift.getId(),
                    otherShift.getId(),
                    currentShift.getStartDatetime().toLocalDate().toString()
                ));
            }
        }

        log.trace("{} rule evaluation complete: {} violation(s)", RULE_NAME, violations.size());
        return violations;
    }

    /**
     * Gets all shifts the employee is assigned to, excluding the current shift.
     */
    private List<Shift> getOtherEmployeeShifts(RuleContext context) {
        String currentShiftId = context.getShift().getId();
        String employeeId = context.getEmployee().getId();

        return context.getAllScheduleAssignments().stream()
            .filter(a -> a.getEmployeeId().equals(employeeId))
            .filter(a -> !a.getShiftId().equals(currentShiftId))
            .map(a -> context.getShiftById(a.getShiftId()))
            .filter(shift -> shift != null)
            .toList();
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

