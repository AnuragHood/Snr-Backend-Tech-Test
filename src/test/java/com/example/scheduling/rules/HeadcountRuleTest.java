package com.example.scheduling.rules;

import com.example.scheduling.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for HeadcountRule (RULE-05).
 *
 * <p>Tests that shifts have the minimum required number of employees (WARNING severity).</p>
 */
@DisplayName("RULE-05: Minimum Headcount")
class HeadcountRuleTest {

    private HeadcountRule rule;
    private Employee employee;
    private Schedule schedule;

    @BeforeEach
    void setUp() {
        rule = new HeadcountRule();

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
            .shiftIds(List.of("shf-01"))
            .build();
    }

    @Nested
    @DisplayName("No Violations")
    class NoViolations {

        @Test
        @DisplayName("Should pass when shift is fully staffed")
        void shouldPassWhenShiftIsFullyStaffed() {
            Shift shift = createShift("shf-01", 2);  // Requires 2 employees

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

            assertTrue(violations.isEmpty(), "No violations expected when shift is fully staffed");
        }

        @Test
        @DisplayName("Should pass when shift is overstaffed")
        void shouldPassWhenShiftIsOverstaffed() {
            Shift shift = createShift("shf-01", 1);  // Requires 1 employee

            // Assign 2 employees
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

            assertTrue(violations.isEmpty(), "No violations expected when shift is overstaffed");
        }

        @Test
        @DisplayName("Should pass when single employee meets headcount of 1")
        void shouldPassWhenSingleEmployeeMeetsHeadcount() {
            Shift shift = createShift("shf-01", 1);  // Requires 1 employee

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

            assertTrue(violations.isEmpty(), "No violations expected when headcount is exactly met");
        }
    }

    @Nested
    @DisplayName("Violations")
    class Violations {

        @Test
        @DisplayName("Should detect warning when shift is understaffed by 1")
        void shouldDetectWarningWhenUnderstaffedByOne() {
            Shift shift = createShift("shf-01", 2);  // Requires 2 employees
            
            Assignment assignment = createAssignment("emp-01", "shf-01");  // Only 1 assigned
            
            RuleContext context = RuleContext.builder()
                .assignment(assignment)
                .employee(employee)
                .shift(shift)
                .schedule(schedule)
                .allScheduleAssignments(List.of(assignment))
                .allScheduleShifts(List.of(shift))
                .build();
            
            List<Violation> violations = rule.evaluate(context);
            
            assertFalse(violations.isEmpty(), "Violation expected when understaffed");
            assertEquals(1, violations.size());
            assertEquals(Violation.RULE_UNDERSTAFFED, violations.get(0).getRule());
            assertEquals(Violation.SEVERITY_WARNING, violations.get(0).getSeverity());
            // Message format: "Shift shf-01 requires 2 employees but only 1 are assigned"
            assertTrue(violations.get(0).getMessage().contains("requires 2 employees") ||
                       violations.get(0).getMessage().contains("only 1"));
        }

        @Test
        @DisplayName("Should detect warning when shift is significantly understaffed")
        void shouldDetectWarningWhenSignificantlyUnderstaffed() {
            Shift shift = createShift("shf-01", 5);  // Requires 5 employees
            
            Assignment assignment = createAssignment("emp-01", "shf-01");  // Only 1 assigned
            
            RuleContext context = RuleContext.builder()
                .assignment(assignment)
                .employee(employee)
                .shift(shift)
                .schedule(schedule)
                .allScheduleAssignments(List.of(assignment))
                .allScheduleShifts(List.of(shift))
                .build();
            
            List<Violation> violations = rule.evaluate(context);
            
            assertFalse(violations.isEmpty(), "Violation expected when significantly understaffed");
            assertEquals(Violation.SEVERITY_WARNING, violations.get(0).getSeverity());
            // Message format: "Shift shf-01 requires 5 employees but only 1 are assigned"
            assertTrue(violations.get(0).getMessage().contains("requires 5 employees") ||
                       violations.get(0).getMessage().contains("only 1"));
        }

        @Test
        @DisplayName("Headcount violation should be WARNING, not ERROR")
        void headcountViolationShouldBeWarning() {
            Shift shift = createShift("shf-01", 3);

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

            assertFalse(violations.isEmpty());
            assertEquals(Violation.SEVERITY_WARNING, violations.get(0).getSeverity(),
                "Headcount violations should be warnings, not errors");
            assertFalse(violations.get(0).isError(), "isError() should return false for warnings");
            assertTrue(violations.get(0).isWarning(), "isWarning() should return true");
        }
    }

    private Shift createShift(String id, int requiredHeadcount) {
        return Shift.builder()
            .id(id)
            .startDatetime(LocalDateTime.of(2026, 3, 30, 6, 0))
            .endDatetime(LocalDateTime.of(2026, 3, 30, 14, 0))
            .location("Warehouse A")
            .requiredHeadcount(requiredHeadcount)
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

