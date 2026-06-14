package com.example.scheduling.rules;

import com.example.scheduling.domain.*;
import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Provides context data needed for rule evaluation.
 *
 * <p>This class encapsulates all the information a rule might need to evaluate
 * whether an assignment is valid. It includes:</p>
 *
 * <ul>
 *   <li>The assignment being validated</li>
 *   <li>The employee, shift, and schedule entities referenced by the assignment</li>
 *   <li>All other assignments in the schedule (for detecting conflicts)</li>
 *   <li>All shifts in the schedule (for overlap and scheduling checks)</li>
 * </ul>
 *
 * <p>This class is immutable and thread-safe.</p>
 */
@Getter
@ToString(exclude = {"allScheduleAssignments", "allScheduleShifts", "shiftMap"})
public class RuleContext {

    private final Assignment assignment;
    private final Employee employee;
    private final Shift shift;
    private final Schedule schedule;
    private final List<Assignment> allScheduleAssignments;
    private final List<Shift> allScheduleShifts;

    // Cached map for efficient shift lookups
    private final Map<String, Shift> shiftMap;

    /**
     * Creates a new RuleContext with all required data.
     *
     * @param assignment the assignment being validated (required)
     * @param employee the employee entity (required)
     * @param shift the shift entity (required)
     * @param schedule the schedule entity (required)
     * @param allScheduleAssignments all assignments in the schedule
     * @param allScheduleShifts all shifts in the schedule
     */
    @Builder
    public RuleContext(
            Assignment assignment,
            Employee employee,
            Shift shift,
            Schedule schedule,
            List<Assignment> allScheduleAssignments,
            List<Shift> allScheduleShifts
    ) {
        Objects.requireNonNull(assignment, "assignment must not be null");
        Objects.requireNonNull(employee, "employee must not be null");
        Objects.requireNonNull(shift, "shift must not be null");
        Objects.requireNonNull(schedule, "schedule must not be null");

        this.assignment = assignment;
        this.employee = employee;
        this.shift = shift;
        this.schedule = schedule;
        this.allScheduleAssignments = allScheduleAssignments == null
            ? Collections.emptyList()
            : List.copyOf(allScheduleAssignments);
        this.allScheduleShifts = allScheduleShifts == null
            ? Collections.emptyList()
            : List.copyOf(allScheduleShifts);

        // Build shift lookup map for efficient access
        this.shiftMap = this.allScheduleShifts.stream()
            .collect(Collectors.toUnmodifiableMap(Shift::getId, Function.identity()));
    }

    /**
     * Gets all assignments for the same employee (excluding the current assignment).
     *
     * @return list of other assignments for this employee
     */
    public List<Assignment> getOtherAssignmentsForEmployee() {
        return allScheduleAssignments.stream()
            .filter(a -> a.getEmployeeId().equals(employee.getId()))
            .filter(a -> !a.getId().equals(assignment.getId()))
            .collect(Collectors.toList());
    }

    /**
     * Gets all assignments for a specific shift.
     *
     * @param shiftId the shift ID
     * @return list of assignments for the shift
     */
    public List<Assignment> getAssignmentsForShift(String shiftId) {
        return allScheduleAssignments.stream()
            .filter(a -> a.getShiftId().equals(shiftId))
            .collect(Collectors.toList());
    }

    /**
     * Gets a shift by its ID from the cached map.
     *
     * @param shiftId the shift ID
     * @return the shift, or null if not found
     */
    public Shift getShiftById(String shiftId) {
        return shiftMap.get(shiftId);
    }

    /**
     * Gets all shifts that the employee is currently assigned to.
     *
     * @return list of shifts for this employee
     */
    public List<Shift> getEmployeeShifts() {
        return allScheduleAssignments.stream()
            .filter(a -> a.getEmployeeId().equals(employee.getId()))
            .map(a -> shiftMap.get(a.getShiftId()))
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
    }

    /**
     * Gets the count of employees assigned to a specific shift.
     *
     * @param shiftId the shift ID
     * @return the number of employees assigned
     */
    public int getAssignmentCountForShift(String shiftId) {
        return (int) allScheduleAssignments.stream()
            .filter(a -> a.getShiftId().equals(shiftId))
            .count();
    }

    /**
     * Checks if the employee is already assigned to the shift in the current context.
     *
     * @return true if this is a duplicate assignment
     */
    public boolean isDuplicateAssignment() {
        return allScheduleAssignments.stream()
            .filter(a -> !a.getId().equals(assignment.getId()))
            .anyMatch(a -> a.getEmployeeId().equals(employee.getId())
                && a.getShiftId().equals(shift.getId()));
    }
}

