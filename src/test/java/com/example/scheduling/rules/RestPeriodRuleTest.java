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
 * Unit tests for RestPeriodRule (RULE-02).
 *
 * <p>Tests that employees have at least 11 hours rest between shifts.</p>
 */
@DisplayName("RULE-02: Minimum 11-Hour Rest Period")
class RestPeriodRuleTest {

    private RestPeriodRule rule;
    private Employee employee;
    private Schedule schedule;

    @BeforeEach
    void setUp() {
        rule = new RestPeriodRule();

        employee = Employee.builder()
            .id("emp-01")
            .name("Alice Johnson")
            .email("alice@example.com")
            .contractType(ContractType.FULL_TIME)
            .maxWeeklyHours(40)
            .skills(List.of("FORKLIFT_CERTIFIED"))
            .availabilityWindows(Map.of(
                DayOfWeek.MONDAY, List.of(new TimeWindow(LocalTime.of(0, 0), LocalTime.of(23, 59))),
                DayOfWeek.TUESDAY, List.of(new TimeWindow(LocalTime.of(0, 0), LocalTime.of(23, 59)))
            ))
            .build();

        schedule = Schedule.builder()
            .id("sch-01")
            .name("Test Schedule")
            .startDate(java.time.LocalDate.of(2026, 3, 30))
            .endDate(java.time.LocalDate.of(2026, 4, 5))
            .shiftIds(List.of("shf-01", "shf-02"))
            .build();
    }

    @Nested
    @DisplayName("No Violations")
    class NoViolations {

        @Test
        @DisplayName("Should pass when rest period is exactly 11 hours")
        void shouldPassWhenRestPeriodIsExactly11Hours() {
            // Shift 1 ends at 14:00, Shift 2 starts at 01:00 next day (11 hours gap)
            Shift shift1 = Shift.builder()
                .id("shf-01")
                .startDatetime(LocalDateTime.of(2026, 3, 30, 6, 0))
                .endDatetime(LocalDateTime.of(2026, 3, 30, 14, 0))
                .location("Warehouse A")
                .requiredHeadcount(1)
                .requiredSkills(List.of())
                .build();

            Shift shift2 = Shift.builder()
                .id("shf-02")
                .startDatetime(LocalDateTime.of(2026, 3, 31, 1, 0))  // 11 hours after shift1 ends
                .endDatetime(LocalDateTime.of(2026, 3, 31, 9, 0))
                .location("Warehouse A")
                .requiredHeadcount(1)
                .requiredSkills(List.of())
                .build();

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

            assertTrue(violations.isEmpty(), "No violations expected when rest is exactly 11 hours");
        }

        @Test
        @DisplayName("Should pass when rest period is more than 11 hours")
        void shouldPassWhenRestPeriodIsMoreThan11Hours() {
            Shift shift1 = Shift.builder()
                .id("shf-01")
                .startDatetime(LocalDateTime.of(2026, 3, 30, 6, 0))
                .endDatetime(LocalDateTime.of(2026, 3, 30, 14, 0))
                .location("Warehouse A")
                .requiredHeadcount(1)
                .requiredSkills(List.of())
                .build();

            Shift shift2 = Shift.builder()
                .id("shf-02")
                .startDatetime(LocalDateTime.of(2026, 3, 31, 6, 0))  // 16 hours after shift1 ends
                .endDatetime(LocalDateTime.of(2026, 3, 31, 14, 0))
                .location("Warehouse A")
                .requiredHeadcount(1)
                .requiredSkills(List.of())
                .build();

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

            assertTrue(violations.isEmpty(), "No violations expected when rest is more than 11 hours");
        }

        @Test
        @DisplayName("Should pass when employee has only one shift")
        void shouldPassWhenEmployeeHasOnlyOneShift() {
            Shift shift = Shift.builder()
                .id("shf-01")
                .startDatetime(LocalDateTime.of(2026, 3, 30, 6, 0))
                .endDatetime(LocalDateTime.of(2026, 3, 30, 14, 0))
                .location("Warehouse A")
                .requiredHeadcount(1)
                .requiredSkills(List.of())
                .build();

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
    }

    @Nested
    @DisplayName("Violations")
    class Violations {

        @Test
        @DisplayName("Should detect violation when rest is less than 11 hours")
        void shouldDetectViolationWhenRestIsLessThan11Hours() {
            // Shift 1 ends at 14:00, Shift 2 starts at 22:00 same day (8 hours gap)
            Shift shift1 = Shift.builder()
                .id("shf-01")
                .startDatetime(LocalDateTime.of(2026, 3, 30, 6, 0))
                .endDatetime(LocalDateTime.of(2026, 3, 30, 14, 0))
                .location("Warehouse A")
                .requiredHeadcount(1)
                .requiredSkills(List.of())
                .build();

            Shift shift2 = Shift.builder()
                .id("shf-02")
                .startDatetime(LocalDateTime.of(2026, 3, 30, 22, 0))  // Only 8 hours rest
                .endDatetime(LocalDateTime.of(2026, 3, 31, 6, 0))
                .location("Warehouse A")
                .requiredHeadcount(1)
                .requiredSkills(List.of())
                .build();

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

            assertFalse(violations.isEmpty(), "Violation expected when rest is less than 11 hours");
            assertEquals(1, violations.size());
            assertEquals(Violation.RULE_REST_VIOLATION, violations.get(0).getRule());
            assertEquals(Violation.SEVERITY_ERROR, violations.get(0).getSeverity());
            assertTrue(violations.get(0).getMessage().contains("8"));
        }

        @Test
        @DisplayName("Should detect violation when rest is just under 11 hours")
        void shouldDetectViolationWhenRestIsJustUnder11Hours() {
            Shift shift1 = Shift.builder()
                .id("shf-01")
                .startDatetime(LocalDateTime.of(2026, 3, 30, 6, 0))
                .endDatetime(LocalDateTime.of(2026, 3, 30, 14, 0))
                .location("Warehouse A")
                .requiredHeadcount(1)
                .requiredSkills(List.of())
                .build();

            Shift shift2 = Shift.builder()
                .id("shf-02")
                .startDatetime(LocalDateTime.of(2026, 3, 31, 0, 30))  // 10.5 hours rest
                .endDatetime(LocalDateTime.of(2026, 3, 31, 8, 30))
                .location("Warehouse A")
                .requiredHeadcount(1)
                .requiredSkills(List.of())
                .build();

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

            assertFalse(violations.isEmpty(), "Violation expected when rest is just under 11 hours");
            assertEquals(Violation.RULE_REST_VIOLATION, violations.get(0).getRule());
        }

        @Test
        @DisplayName("Should detect violation for back-to-back shifts (0 hours rest)")
        void shouldDetectViolationForBackToBackShifts() {
            Shift shift1 = Shift.builder()
                .id("shf-01")
                .startDatetime(LocalDateTime.of(2026, 3, 30, 6, 0))
                .endDatetime(LocalDateTime.of(2026, 3, 30, 14, 0))
                .location("Warehouse A")
                .requiredHeadcount(1)
                .requiredSkills(List.of())
                .build();

            Shift shift2 = Shift.builder()
                .id("shf-02")
                .startDatetime(LocalDateTime.of(2026, 3, 30, 14, 0))  // 0 hours rest
                .endDatetime(LocalDateTime.of(2026, 3, 30, 22, 0))
                .location("Warehouse A")
                .requiredHeadcount(1)
                .requiredSkills(List.of())
                .build();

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

            assertFalse(violations.isEmpty(), "Violation expected for back-to-back shifts");
        }
    }

    private Assignment createAssignment(String employeeId, String shiftId) {
        return Assignment.builder()
            .employeeId(employeeId)
            .shiftId(shiftId)
            .scheduleId("sch-01")
            .build();
    }
}

