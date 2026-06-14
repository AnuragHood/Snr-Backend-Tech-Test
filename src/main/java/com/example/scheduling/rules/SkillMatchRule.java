package com.example.scheduling.rules;

import com.example.scheduling.domain.Employee;
import com.example.scheduling.domain.Shift;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * RULE-04: Skill Match
 *
 * <p>An employee assigned to a shift must possess ALL skills required by that shift.
 * Assignments to shifts with no required skills are always valid for any employee.</p>
 *
 * <h3>Rule Logic:</h3>
 * <ol>
 *   <li>Get the shift's required skills list</li>
 *   <li>If the list is empty, no validation needed → pass</li>
 *   <li>For each required skill, check if employee has it</li>
 *   <li>If any skill is missing, create a violation with the list of missing skills</li>
 * </ol>
 *
 * <h3>Example Violation:</h3>
 * <pre>
 * Shift requires: ["FORKLIFT_CERTIFIED", "FIRST_AID"]
 * Employee has: ["FIRST_AID"]
 * Missing: ["FORKLIFT_CERTIFIED"] → Violation
 * </pre>
 *
 * <h3>Test Cases:</h3>
 * <ul>
 *   <li>No violation: Shift has no required skills</li>
 *   <li>No violation: Employee has all required skills</li>
 *   <li>No violation: Employee has MORE skills than required</li>
 *   <li>Violation: Employee missing one required skill</li>
 *   <li>Violation: Employee has none of the required skills</li>
 * </ul>
 */
@Slf4j
@Component
public class SkillMatchRule implements Rule {

    private static final String RULE_NAME = Violation.RULE_SKILL_MISMATCH;
    private static final int PRIORITY = 5; // Very high priority - check first

    @Override
    public List<Violation> evaluate(RuleContext context) {
        log.trace("Evaluating {} rule for employee {} and shift {}",
            RULE_NAME, context.getEmployee().getId(), context.getShift().getId());

        Shift shift = context.getShift();
        Employee employee = context.getEmployee();

        List<String> requiredSkills = shift.getRequiredSkills();

        // No skills required means any employee qualifies
        if (requiredSkills == null || requiredSkills.isEmpty()) {
            log.trace("Shift has no required skills, skipping validation");
            return Collections.emptyList();
        }

        // Find missing skills
        List<String> missingSkills = findMissingSkills(employee, requiredSkills);

        if (!missingSkills.isEmpty()) {
            log.debug("Employee {} is missing skills {} for shift {}",
                employee.getId(), missingSkills, shift.getId());

            return List.of(Violation.skillMismatch(
                employee.getId(),
                employee.getName(),
                shift.getId(),
                missingSkills
            ));
        }

        log.trace("{} rule evaluation complete: no violations", RULE_NAME);
        return Collections.emptyList();
    }

    /**
     * Finds skills that the employee is missing from the required set.
     *
     * @param employee the employee to check
     * @param requiredSkills the skills required by the shift
     * @return list of missing skills
     */
    private List<String> findMissingSkills(Employee employee, List<String> requiredSkills) {
        List<String> missing = new ArrayList<>();

        for (String skill : requiredSkills) {
            if (!employee.hasSkill(skill)) {
                missing.add(skill);
            }
        }

        return missing;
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

