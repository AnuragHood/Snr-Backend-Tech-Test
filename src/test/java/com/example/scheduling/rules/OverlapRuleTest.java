package com.example.scheduling.rules;

import com.example.scheduling.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for OverlapRule (RULE-01).
 *
 * <p>Tests that an employee cannot be assigned to overlapping shifts.</p>
 */
@DisplayName("RULE-01: No Overlapping Shifts")
class OverlapRuleTest {

    private OverlapRule rule;
    private Employee employee;
    private Schedule schedule;

    @BeforeEach
    void setUp() {
        rule = new OverlapRule();

        employee = Employee.builder()
            .id("emp-01")
            .name("Alice Johnson")
            .email("alice@example.com")
            .contractType(ContractType.FULL_TIME)
            .maxWeeklyHours(40)
            .skills(List.of("FORKLIFT_CERTIFIED"))
            .availabilityWindows(Map.of(
                DayOfWeek.MONDAY, List.of(new TimeWindow(LocalTime.of(6, 0), LocalTime.of(22, 0)))
            ))
            .build();

        schedule = Schedule.builder()
            .id("sch-01")
            .name("Test Schedule")
            .startDate(java.time.LocalDate.of(2026, 3, 30))
            .endDate(java.time.LocalDate.of(2026, 4, 5))
            .shiftIds(List.of("shf-01", "shf-02", "shf-03"))
            .build();
    }

    @Nested
    @DisplayName("No Violations")
    class NoViolations {

        @Test
        @DisplayName("Should pass when shifts don't overlap")
        void shouldPassWhenShiftsDontOverlap() {
            // Shift 1: 06:00-14:00
            Shift shift1 = createShift("shf-01", 6, 14);
            // Shift 2: 14:00-22:00 (starts exactly when shift1 ends)
            Shift shift2 = createShift("shf-02", 14, 22);

            Assignment existingAssignment = createAssignment("emp-01", "shf-01");
            Assignment newAssignment = createAssignment("emp-01", "shf-02");

            RuleContext context = RuleContext.builder()
                .assignment(newAssignment)
                .employee(employee)
                .shift(shift2)
                .schedule(schedule)
                .allScheduleAssignments(List.of(existingAssignment, newAssignment))
                .allScheduleShifts(List.of(shift1, shift2))
                .build();

            List<Violation> violations = rule.evaluate(context);

            assertTrue(violations.isEmpty(), "No violations expected for non-overlapping shifts");
        }

        @Test
        @DisplayName("Should pass when employee has only one shift")
        void shouldPassWhenEmployeeHasOnlyOneShift() {
            Shift shift = createShift("shf-01", 6, 14);
            Assignment assignment = createAssignment("emp-01", "shf-01");

            RuleContext context = RuleContext.builder()
                .assignment(assignment)
                .employee(employee)
                .shift(shift)
                .schedule(schedule)
                .allScheduleAssignments(List.of(assignment))
                .allScheduleShifts(List.of(shift))
                .build();

            List<Violation> violations = rule.evaluate(context);

            assertTrue(violations.isEmpty(), "No violations expected for single shift");
        }

        @Test
        @DisplayName("Should pass when same shift is assigned to different employees")
        void shouldPassWhenSameShiftAssignedToDifferentEmployees() {
            Shift shift = createShift("shf-01", 6, 14);

            Assignment assignment1 = createAssignment("emp-01", "shf-01");
            Assignment assignment2 = createAssignment("emp-02", "shf-01");

            RuleContext context = RuleContext.builder()
                .assignment(assignment1)
                .employee(employee)
                .shift(shift)
                .schedule(schedule)
                .allScheduleAssignments(List.of(assignment1, assignment2))
                .allScheduleShifts(List.of(shift))
                .build();

            List<Violation> violations = rule.evaluate(context);

            assertTrue(violations.isEmpty(), "No violations expected when different employees have same shift");
        }
    }

    @Nested
    @DisplayName("Violations")
    class Violations {

        @Test
        @DisplayName("Should detect overlap when shifts overlap at the middle")
        void shouldDetectOverlapWhenShiftsOverlapAtMiddle() {
            // Shift 1: 06:00-14:00
            Shift shift1 = createShift("shf-01", 6, 14);
            // Shift 2: 10:00-18:00 (overlaps 10:00-14:00)
            Shift shift2 = createShift("shf-02", 10, 18);

            Assignment existingAssignment = createAssignment("emp-01", "shf-01");
            Assignment newAssignment = createAssignment("emp-01", "shf-02");

            RuleContext context = RuleContext.builder()
                .assignment(newAssignment)
                .employee(employee)
                .shift(shift2)
                .schedule(schedule)
                .allScheduleAssignments(List.of(existingAssignment, newAssignment))
                .allScheduleShifts(List.of(shift1, shift2))
                .build();

            List<Violation> violations = rule.evaluate(context);

            assertFalse(violations.isEmpty(), "Violation expected for overlapping shifts");
            assertEquals(1, violations.size());
            assertEquals(Violation.RULE_OVERLAP, violations.get(0).getRule());
            assertEquals(Violation.SEVERITY_ERROR, violations.get(0).getSeverity());
            assertTrue(violations.get(0).getAffectedShiftIds().containsAll(List.of("shf-01", "shf-02")));
        }

        @Test
        @DisplayName("Should detect overlap when one shift is contained in another")
        void shouldDetectOverlapWhenShiftIsContainedInAnother() {
            // Shift 1: 06:00-18:00 (12 hours)
            Shift shift1 = createShift("shf-01", 6, 18);
            // Shift 2: 10:00-14:00 (contained within shift1)
            Shift shift2 = createShift("shf-02", 10, 14);

            Assignment existingAssignment = createAssignment("emp-01", "shf-01");
            Assignment newAssignment = createAssignment("emp-01", "shf-02");

            RuleContext context = RuleContext.builder()
                .assignment(newAssignment)
                .employee(employee)
                .shift(shift2)
                .schedule(schedule)
                .allScheduleAssignments(List.of(existingAssignment, newAssignment))
                .allScheduleShifts(List.of(shift1, shift2))
                .build();

            List<Violation> violations = rule.evaluate(context);

            assertFalse(violations.isEmpty(), "Violation expected when shift is contained in another");
            assertEquals(Violation.RULE_OVERLAP, violations.get(0).getRule());
        }

        @Test
        @DisplayName("Should detect overlap when shifts are identical")
        void shouldDetectOverlapWhenShiftsAreIdentical() {
            Shift shift1 = createShift("shf-01", 6, 14);
            Shift shift2 = createShift("shf-02", 6, 14);

            Assignment existingAssignment = createAssignment("emp-01", "shf-01");
            Assignment newAssignment = createAssignment("emp-01", "shf-02");

            RuleContext context = RuleContext.builder()
                .assignment(newAssignment)
                .employee(employee)
                .shift(shift2)
                .schedule(schedule)
                .allScheduleAssignments(List.of(existingAssignment, newAssignment))
                .allScheduleShifts(List.of(shift1, shift2))
                .build();

            List<Violation> violations = rule.evaluate(context);

            assertFalse(violations.isEmpty(), "Violation expected for identical shift times");
        }
    }

    private Shift createShift(String id, int startHour, int endHour) {
        return Shift.builder()
            .id(id)
            .startDatetime(LocalDateTime.of(2026, 3, 30, startHour, 0))
            .endDatetime(LocalDateTime.of(2026, 3, 30, endHour, 0))
            .location("Warehouse A")
            .requiredHeadcount(1)
            .requiredSkills(List.of())
            .build();
    }

    private Assignment createAssignment(String employeeId, String shiftId) {
        return Assignment.builder()
            .employeeId(employeeId)
            .shiftId(shiftId)
            .scheduleId("sch-01")
            .build();
    }
}

