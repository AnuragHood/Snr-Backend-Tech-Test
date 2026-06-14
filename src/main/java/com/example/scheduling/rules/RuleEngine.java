package com.example.scheduling.rules;

import com.example.scheduling.domain.*;
import com.example.scheduling.repository.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Orchestrates the execution of business rules for schedule validation.
 *
 * <p>The rule engine collects all {@link Rule} implementations from the Spring
 * context and executes them in priority order when validating assignments.</p>
 *
 * <h3>Usage:</h3>
 * <pre>{@code
 * // Evaluate a single assignment
 * RuleContext context = RuleContext.builder()
 *     .assignment(assignment)
 *     .employee(employee)
 *     .shift(shift)
 *     .schedule(schedule)
 *     .allScheduleAssignments(assignments)
 *     .allScheduleShifts(shifts)
 *     .build();
 * List<Violation> violations = ruleEngine.evaluateAssignment(context);
 *
 * // Evaluate all assignments in a schedule
 * List<Violation> allViolations = ruleEngine.evaluateSchedule(scheduleId);
 * }</pre>
 *
 * <p>This class is thread-safe when the underlying rules are stateless.</p>
 */
@Slf4j
@Component
public class RuleEngine {

    private final List<Rule> rules;
    private final EmployeeRepository employeeRepository;
    private final ShiftRepository shiftRepository;
    private final ScheduleRepository scheduleRepository;
    private final AssignmentRepository assignmentRepository;

    /**
     * Creates a new RuleEngine with the given rules and repositories.
     *
     * <p>Rules are automatically sorted by priority (lower values first).</p>
     *
     * @param rules all rule implementations (injected by Spring)
     * @param employeeRepository the employee repository
     * @param shiftRepository the shift repository
     * @param scheduleRepository the schedule repository
     * @param assignmentRepository the assignment repository
     */
    public RuleEngine(
            List<Rule> rules,
            EmployeeRepository employeeRepository,
            ShiftRepository shiftRepository,
            ScheduleRepository scheduleRepository,
            AssignmentRepository assignmentRepository
    ) {
        // Sort rules by priority
        this.rules = rules.stream()
            .sorted(Comparator.comparingInt(Rule::getPriority))
            .collect(Collectors.toList());
        this.employeeRepository = employeeRepository;
        this.shiftRepository = shiftRepository;
        this.scheduleRepository = scheduleRepository;
        this.assignmentRepository = assignmentRepository;

        log.info("RuleEngine initialized with {} rules: {}",
            this.rules.size(),
            this.rules.stream().map(Rule::getRuleName).collect(Collectors.joining(", ")));
    }

    /**
     * Evaluates all rules against a single assignment.
     *
     * @param context the rule context containing the assignment and related data
     * @return a list of all violations found (never null)
     */
    public List<Violation> evaluateAssignment(RuleContext context) {
        Objects.requireNonNull(context, "context must not be null");

        log.debug("Evaluating assignment: employeeId={}, shiftId={}, scheduleId={}",
            context.getAssignment().getEmployeeId(),
            context.getAssignment().getShiftId(),
            context.getAssignment().getScheduleId());

        List<Violation> allViolations = new ArrayList<>();

        for (Rule rule : rules) {
            try {
                log.trace("Running rule: {}", rule.getRuleName());
                List<Violation> violations = rule.evaluate(context);

                if (violations != null && !violations.isEmpty()) {
                    log.debug("Rule {} found {} violation(s)", rule.getRuleName(), violations.size());
                    allViolations.addAll(violations);

                    // Check if this is a terminating rule
                    if (rule.isTerminating()) {
                        log.debug("Terminating rule {} triggered, stopping evaluation", rule.getRuleName());
                        break;
                    }
                }
            } catch (Exception e) {
                log.error("Error executing rule {}: {}", rule.getRuleName(), e.getMessage(), e);
                // Continue with other rules even if one fails
            }
        }

        log.debug("Assignment evaluation complete: {} total violation(s)", allViolations.size());
        return allViolations;
    }

    /**
     * Validates an assignment before it is saved.
     *
     * <p>This method builds the full context and runs all rules. It should be
     * called before saving a new assignment to detect violations early.</p>
     *
     * @param assignment the assignment to validate
     * @return a list of violations found
     * @throws IllegalArgumentException if required entities are not found
     */
    public List<Violation> validateAssignment(Assignment assignment) {
        Objects.requireNonNull(assignment, "assignment must not be null");

        // Load related entities
        Employee employee = employeeRepository.findById(assignment.getEmployeeId())
            .orElseThrow(() -> new IllegalArgumentException(
                "Employee not found: " + assignment.getEmployeeId()));

        Shift shift = shiftRepository.findById(assignment.getShiftId())
            .orElseThrow(() -> new IllegalArgumentException(
                "Shift not found: " + assignment.getShiftId()));

        Schedule schedule = scheduleRepository.findById(assignment.getScheduleId())
            .orElseThrow(() -> new IllegalArgumentException(
                "Schedule not found: " + assignment.getScheduleId()));

        // Load all assignments and shifts for the schedule
        List<Assignment> allAssignments = assignmentRepository.findByScheduleId(schedule.getId());
        List<Shift> allShifts = shiftRepository.findAllByIdIn(schedule.getShiftIds());

        // Build context and evaluate
        RuleContext context = RuleContext.builder()
            .assignment(assignment)
            .employee(employee)
            .shift(shift)
            .schedule(schedule)
            .allScheduleAssignments(allAssignments)
            .allScheduleShifts(allShifts)
            .build();

        return evaluateAssignment(context);
    }

    /**
     * Evaluates all assignments in a schedule and returns all violations.
     *
     * <p>This is used for the GET /schedules/{id}/conflicts endpoint.</p>
     *
     * @param scheduleId the schedule ID
     * @return a list of all violations in the schedule
     * @throws IllegalArgumentException if the schedule is not found
     */
    public List<Violation> evaluateSchedule(String scheduleId) {
        Objects.requireNonNull(scheduleId, "scheduleId must not be null");

        log.debug("Evaluating all assignments for schedule: {}", scheduleId);

        // Load schedule
        Schedule schedule = scheduleRepository.findById(scheduleId)
            .orElseThrow(() -> new IllegalArgumentException(
                "Schedule not found: " + scheduleId));

        // Load all assignments and shifts
        List<Assignment> allAssignments = assignmentRepository.findByScheduleId(scheduleId);
        List<Shift> allShifts = shiftRepository.findAllByIdIn(schedule.getShiftIds());

        log.debug("Found {} assignments and {} shifts to evaluate",
            allAssignments.size(), allShifts.size());

        // Collect all violations
        List<Violation> allViolations = new ArrayList<>();
        Set<String> evaluatedViolationKeys = new HashSet<>();

        // Evaluate each assignment
        for (Assignment assignment : allAssignments) {
            Employee employee = employeeRepository.findById(assignment.getEmployeeId())
                .orElse(null);
            Shift shift = shiftRepository.findById(assignment.getShiftId())
                .orElse(null);

            if (employee == null || shift == null) {
                log.warn("Skipping assignment with missing entities: employeeId={}, shiftId={}",
                    assignment.getEmployeeId(), assignment.getShiftId());
                continue;
            }

            RuleContext context = RuleContext.builder()
                .assignment(assignment)
                .employee(employee)
                .shift(shift)
                .schedule(schedule)
                .allScheduleAssignments(allAssignments)
                .allScheduleShifts(allShifts)
                .build();

            List<Violation> violations = evaluateAssignment(context);

            // Deduplicate violations (some rules might report the same violation from different assignments)
            for (Violation v : violations) {
                String key = createViolationKey(v);
                if (!evaluatedViolationKeys.contains(key)) {
                    evaluatedViolationKeys.add(key);
                    allViolations.add(v);
                }
            }
        }

        // Also check for understaffed shifts (these aren't tied to specific assignments)
        allViolations.addAll(checkUnderstaffedShifts(allShifts, allAssignments));

        log.info("Schedule {} evaluation complete: {} total violation(s)",
            scheduleId, allViolations.size());

        return allViolations;
    }

    /**
     * Checks all shifts for understaffing.
     *
     * @param shifts all shifts in the schedule
     * @param assignments all assignments in the schedule
     * @return list of understaffed violations
     */
    private List<Violation> checkUnderstaffedShifts(List<Shift> shifts, List<Assignment> assignments) {
        List<Violation> violations = new ArrayList<>();

        for (Shift shift : shifts) {
            long assignedCount = assignments.stream()
                .filter(a -> a.getShiftId().equals(shift.getId()))
                .count();

            if (assignedCount < shift.getRequiredHeadcount()) {
                violations.add(Violation.understaffed(
                    shift.getId(),
                    shift.getRequiredHeadcount(),
                    (int) assignedCount
                ));
            }
        }

        return violations;
    }

    /**
     * Creates a unique key for a violation to detect duplicates.
     *
     * @param violation the violation
     * @return a unique key string
     */
    private String createViolationKey(Violation violation) {
        return violation.getRule() + ":" +
            violation.getAffectedEmployeeId() + ":" +
            String.join(",", violation.getAffectedShiftIds());
    }

    /**
     * Checks if any violations in the list are errors (hard constraint violations).
     *
     * @param violations the list of violations
     * @return true if any violation has severity ERROR
     */
    public boolean hasErrors(List<Violation> violations) {
        if (violations == null || violations.isEmpty()) {
            return false;
        }
        return violations.stream().anyMatch(Violation::isError);
    }

    /**
     * Checks if any violations in the list are warnings.
     *
     * @param violations the list of violations
     * @return true if any violation has severity WARNING
     */
    public boolean hasWarnings(List<Violation> violations) {
        if (violations == null || violations.isEmpty()) {
            return false;
        }
        return violations.stream().anyMatch(Violation::isWarning);
    }

    /**
     * Filters violations to include only errors.
     *
     * @param violations the list of violations
     * @return a list containing only ERROR violations
     */
    public List<Violation> getErrors(List<Violation> violations) {
        if (violations == null) {
            return Collections.emptyList();
        }
        return violations.stream()
            .filter(Violation::isError)
            .collect(Collectors.toList());
    }

    /**
     * Filters violations to include only warnings.
     *
     * @param violations the list of violations
     * @return a list containing only WARNING violations
     */
    public List<Violation> getWarnings(List<Violation> violations) {
        if (violations == null) {
            return Collections.emptyList();
        }
        return violations.stream()
            .filter(Violation::isWarning)
            .collect(Collectors.toList());
    }

    /**
     * Gets the list of registered rules.
     *
     * @return an unmodifiable list of rules
     */
    public List<Rule> getRules() {
        return Collections.unmodifiableList(rules);
    }
}

