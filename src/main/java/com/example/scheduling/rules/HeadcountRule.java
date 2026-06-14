package com.example.scheduling.rules;

import com.example.scheduling.domain.Shift;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * RULE-05: Minimum Headcount
 *
 * <p>A shift must have at least the required number of employees assigned
 * to be considered fully covered. This is a WARNING-level rule since
 * understaffing is a concern but not a hard constraint violation.</p>
 *
 * <h3>Rule Logic:</h3>
 * <ol>
 *   <li>Get the shift's required headcount</li>
 *   <li>Count all assignments for this shift (including the current one)</li>
 *   <li>If count is less than required, create a warning</li>
 * </ol>
 *
 * <h3>Note:</h3>
 * <p>This rule is typically evaluated for informational purposes. The RuleEngine
 * also has a dedicated method to check all shifts for understaffing at once.</p>
 *
 * <h3>Example Violation:</h3>
 * <pre>
 * Shift requires: 3 employees
 * Currently assigned: 2 employees
 * → WARNING: Understaffed by 1
 * </pre>
 *
 * <h3>Test Cases:</h3>
 * <ul>
 *   <li>No violation: Exact headcount met (2 required, 2 assigned)</li>
 *   <li>No violation: Overstaffed (2 required, 3 assigned)</li>
 *   <li>Warning: Understaffed (3 required, 2 assigned)</li>
 *   <li>Warning: Empty shift (2 required, 0 assigned)</li>
 * </ul>
 */
@Slf4j
@Component
public class HeadcountRule implements Rule {

    private static final String RULE_NAME = Violation.RULE_UNDERSTAFFED;
    private static final int PRIORITY = 100; // Lower priority - informational

    @Override
    public List<Violation> evaluate(RuleContext context) {
        log.trace("Evaluating {} rule for shift {}", RULE_NAME, context.getShift().getId());

        Shift shift = context.getShift();
        int requiredCount = shift.getRequiredHeadcount();

        // Count assignments for this shift (including current assignment)
        int currentCount = countAssignmentsForShift(context);

        log.trace("Shift {} has {}/{} employees assigned",
            shift.getId(), currentCount, requiredCount);

        if (currentCount < requiredCount) {
            log.debug("Shift {} is understaffed: {}/{} employees",
                shift.getId(), currentCount, requiredCount);

            return List.of(Violation.understaffed(
                shift.getId(),
                requiredCount,
                currentCount
            ));
        }

        log.trace("{} rule evaluation complete: no violations", RULE_NAME);
        return Collections.emptyList();
    }

    /**
     * Counts the number of unique employees assigned to the shift.
     *
     * <p>This includes the current assignment being evaluated.</p>
     */
    private int countAssignmentsForShift(RuleContext context) {
        String shiftId = context.getShift().getId();

        long count = context.getAllScheduleAssignments().stream()
            .filter(a -> a.getShiftId().equals(shiftId))
            .count();

        // Add 1 if the current assignment is not yet in the list
        boolean currentAssignmentInList = context.getAllScheduleAssignments().stream()
            .anyMatch(a -> a.getId().equals(context.getAssignment().getId()));

        if (!currentAssignmentInList) {
            count++;
        }

        return (int) count;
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

