package com.example.scheduling.rules;

import com.example.scheduling.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for WeeklyHoursRule (RULE-03).
 *
 * <p>Tests that employees don't exceed their weekly hour limit in any rolling 7-day window.</p>
 */
@DisplayName("RULE-03: Weekly Hours Limit")
class WeeklyHoursRuleTest {

    private WeeklyHoursRule rule;
    private Schedule schedule;

    @BeforeEach
    void setUp() {
        rule = new WeeklyHoursRule();

        schedule = Schedule.builder()
            .id("sch-01")
            .name("Test Schedule")
            .startDate(java.time.LocalDate.of(2026, 3, 23))
            .endDate(java.time.LocalDate.of(2026, 4, 5))
            .shiftIds(List.of("shf-01", "shf-02", "shf-03", "shf-04", "shf-05", "shf-06"))
            .build();
    }

    @Nested
    @DisplayName("No Violations")
    class NoViolations {

        @Test
        @DisplayName("Should pass when under weekly limit for full-time employee")
        void shouldPassWhenUnderWeeklyLimitFullTime() {
            Employee employee = createEmployee("emp-01", ContractType.FULL_TIME, 40);

            // Create 4 x 8-hour shifts = 32 hours (under 40 limit)
            List<Shift> shifts = new ArrayList<>();
            List<Assignment> assignments = new ArrayList<>();

            for (int i = 0; i < 4; i++) {
                Shift shift = createShift("shf-0" + (i + 1), 2026, 3, 23 + i, 6, 14);
                shifts.add(shift);
                assignments.add(createAssignment("emp-01", shift.getId()));
            }

            // Add a new 8-hour shift = total 40 hours
            Shift newShift = createShift("shf-05", 2026, 3, 27, 6, 14);
            shifts.add(newShift);
            Assignment newAssignment = createAssignment("emp-01", "shf-05");
            assignments.add(newAssignment);

            RuleContext context = RuleContext.builder()
                .assignment(newAssignment)
                .employee(employee)
                .shift(newShift)
                .schedule(schedule)
                .allScheduleAssignments(assignments)
                .allScheduleShifts(shifts)
                .build();

            List<Violation> violations = rule.evaluate(context);

            assertTrue(violations.isEmpty(), "No violations expected when at exactly 40 hours");
        }

        @Test
        @DisplayName("Should pass when under weekly limit for part-time employee")
        void shouldPassWhenUnderWeeklyLimitPartTime() {
            Employee employee = createEmployee("emp-01", ContractType.PART_TIME, 20);

            // Create 2 x 8-hour shifts = 16 hours
            Shift shift1 = createShift("shf-01", 2026, 3, 23, 6, 14);
            Shift shift2 = createShift("shf-02", 2026, 3, 24, 6, 14);
            Assignment assignment1 = createAssignment("emp-01", "shf-01");
            Assignment assignment2 = createAssignment("emp-01", "shf-02");

            // Add a 4-hour shift = total 20 hours (at limit)
            Shift newShift = createShift("shf-03", 2026, 3, 25, 6, 10);
            Assignment newAssignment = createAssignment("emp-01", "shf-03");

            RuleContext context = RuleContext.builder()
                .assignment(newAssignment)
                .employee(employee)
                .shift(newShift)
                .schedule(schedule)
                .allScheduleAssignments(List.of(assignment1, assignment2, newAssignment))
                .allScheduleShifts(List.of(shift1, shift2, newShift))
                .build();

            List<Violation> violations = rule.evaluate(context);

            assertTrue(violations.isEmpty(), "No violations expected when at exactly 20 hours");
        }

        @Test
        @DisplayName("Should pass when single shift is under limit")
        void shouldPassWhenSingleShiftUnderLimit() {
            Employee employee = createEmployee("emp-01", ContractType.FULL_TIME, 40);

            Shift shift = createShift("shf-01", 2026, 3, 23, 6, 14);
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

            assertTrue(violations.isEmpty(), "No violations expected for single 8-hour shift");
        }
    }

    @Nested
    @DisplayName("Violations")
    class Violations {

        @Test
        @DisplayName("Should detect violation when over weekly limit for full-time employee")
        void shouldDetectViolationWhenOverLimitFullTime() {
            Employee employee = createEmployee("emp-01", ContractType.FULL_TIME, 40);

            // Create 5 x 8-hour shifts = 40 hours
            List<Shift> shifts = new ArrayList<>();
            List<Assignment> assignments = new ArrayList<>();

            for (int i = 0; i < 5; i++) {
                Shift shift = createShift("shf-0" + (i + 1), 2026, 3, 23 + i, 6, 14);
                shifts.add(shift);
                assignments.add(createAssignment("emp-01", shift.getId()));
            }

            // Add a 6th shift = exceeds 40 hours
            Shift newShift = createShift("shf-06", 2026, 3, 28, 6, 14);
            shifts.add(newShift);
            Assignment newAssignment = createAssignment("emp-01", "shf-06");
            assignments.add(newAssignment);

            RuleContext context = RuleContext.builder()
                .assignment(newAssignment)
                .employee(employee)
                .shift(newShift)
                .schedule(schedule)
                .allScheduleAssignments(assignments)
                .allScheduleShifts(shifts)
                .build();

            List<Violation> violations = rule.evaluate(context);

            assertFalse(violations.isEmpty(), "Violation expected when exceeding 40 hours");
            assertEquals(Violation.RULE_WEEKLY_HOURS_EXCEEDED, violations.get(0).getRule());
            assertEquals(Violation.SEVERITY_ERROR, violations.get(0).getSeverity());
            assertTrue(violations.get(0).getMessage().contains("48") ||
                       violations.get(0).getMessage().contains("exceed"));
        }

        @Test
        @DisplayName("Should detect violation when over weekly limit for part-time employee")
        void shouldDetectViolationWhenOverLimitPartTime() {
            Employee employee = createEmployee("emp-01", ContractType.PART_TIME, 20);

            // Create 3 x 8-hour shifts = 24 hours (over 20 limit)
            Shift shift1 = createShift("shf-01", 2026, 3, 23, 6, 14);
            Shift shift2 = createShift("shf-02", 2026, 3, 24, 6, 14);
            Assignment assignment1 = createAssignment("emp-01", "shf-01");
            Assignment assignment2 = createAssignment("emp-01", "shf-02");

            Shift newShift = createShift("shf-03", 2026, 3, 25, 6, 14);
            Assignment newAssignment = createAssignment("emp-01", "shf-03");

            RuleContext context = RuleContext.builder()
                .assignment(newAssignment)
                .employee(employee)
                .shift(newShift)
                .schedule(schedule)
                .allScheduleAssignments(List.of(assignment1, assignment2, newAssignment))
                .allScheduleShifts(List.of(shift1, shift2, newShift))
                .build();

            List<Violation> violations = rule.evaluate(context);

            assertFalse(violations.isEmpty(), "Violation expected when exceeding 20 hours");
            assertEquals(Violation.RULE_WEEKLY_HOURS_EXCEEDED, violations.get(0).getRule());
        }

        @Test
        @DisplayName("Should detect violation in rolling 7-day window spanning weeks")
        void shouldDetectViolationInRolling7DayWindow() {
            Employee employee = createEmployee("emp-01", ContractType.FULL_TIME, 40);

            // Create shifts across week boundary
            // March 27-28: Fri-Sat = 2 x 8 = 16 hours
            Shift shift1 = createShift("shf-01", 2026, 3, 27, 6, 14); // Friday
            Shift shift2 = createShift("shf-02", 2026, 3, 28, 6, 14); // Saturday

            // March 30, 31, April 1, 2 = 4 more shifts
            List<Shift> shifts = new ArrayList<>();
            shifts.add(shift1);
            shifts.add(shift2);

            List<Assignment> assignments = new ArrayList<>();
            assignments.add(createAssignment("emp-01", "shf-01"));
            assignments.add(createAssignment("emp-01", "shf-02"));

            // Add more shifts (March 30, 31, April 1, 2)
            int[] days = {30, 31, 1, 2};
            int[] months = {3, 3, 4, 4};
            for (int i = 0; i < 4; i++) {
                Shift shift = createShift("shf-0" + (i + 3), 2026, months[i], days[i], 6, 14);
                shifts.add(shift);
                assignments.add(createAssignment("emp-01", shift.getId()));
            }

            // The last added shift should push over 40 hours in the rolling 7-day window
            Shift lastShift = shifts.get(shifts.size() - 1);
            Assignment lastAssignment = assignments.get(assignments.size() - 1);

            RuleContext context = RuleContext.builder()
                .assignment(lastAssignment)
                .employee(employee)
                .shift(lastShift)
                .schedule(schedule)
                .allScheduleAssignments(assignments)
                .allScheduleShifts(shifts)
                .build();

            List<Violation> violations = rule.evaluate(context);

            assertFalse(violations.isEmpty(), "Violation expected in rolling 7-day window");
        }
    }

    private Employee createEmployee(String id, ContractType contractType, int maxWeeklyHours) {
        return Employee.builder()
            .id(id)
            .name("Test Employee")
            .email("test@example.com")
            .contractType(contractType)
            .maxWeeklyHours(maxWeeklyHours)
            .skills(List.of("FORKLIFT_CERTIFIED"))
            .availabilityWindows(Map.of(
                DayOfWeek.MONDAY, List.of(new TimeWindow(LocalTime.of(6, 0), LocalTime.of(22, 0))),
                DayOfWeek.TUESDAY, List.of(new TimeWindow(LocalTime.of(6, 0), LocalTime.of(22, 0))),
                DayOfWeek.WEDNESDAY, List.of(new TimeWindow(LocalTime.of(6, 0), LocalTime.of(22, 0))),
                DayOfWeek.THURSDAY, List.of(new TimeWindow(LocalTime.of(6, 0), LocalTime.of(22, 0))),
                DayOfWeek.FRIDAY, List.of(new TimeWindow(LocalTime.of(6, 0), LocalTime.of(22, 0))),
                DayOfWeek.SATURDAY, List.of(new TimeWindow(LocalTime.of(6, 0), LocalTime.of(22, 0))),
                DayOfWeek.SUNDAY, List.of(new TimeWindow(LocalTime.of(6, 0), LocalTime.of(22, 0)))
            ))
            .build();
    }

    private Shift createShift(String id, int year, int month, int day, int startHour, int endHour) {
        return Shift.builder()
            .id(id)
            .startDatetime(LocalDateTime.of(year, month, day, startHour, 0))
            .endDatetime(LocalDateTime.of(year, month, day, endHour, 0))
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

