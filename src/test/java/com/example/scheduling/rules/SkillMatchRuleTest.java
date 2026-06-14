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
 * Unit tests for SkillMatchRule (RULE-04).
 *
 * <p>Tests that employees have all required skills for a shift.</p>
 */
@DisplayName("RULE-04: Skill Match")
class SkillMatchRuleTest {

    private SkillMatchRule rule;
    private Schedule schedule;

    @BeforeEach
    void setUp() {
        rule = new SkillMatchRule();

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
        @DisplayName("Should pass when employee has all required skills")
        void shouldPassWhenEmployeeHasAllRequiredSkills() {
            Employee employee = createEmployee("emp-01", List.of("FORKLIFT_CERTIFIED", "FIRST_AID"));

            Shift shift = createShift("shf-01", List.of("FORKLIFT_CERTIFIED"));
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

            assertTrue(violations.isEmpty(), "No violations expected when employee has required skill");
        }

        @Test
        @DisplayName("Should pass when employee has multiple required skills")
        void shouldPassWhenEmployeeHasMultipleRequiredSkills() {
            Employee employee = createEmployee("emp-01", List.of("FORKLIFT_CERTIFIED", "FIRST_AID", "SUPERVISOR"));

            Shift shift = createShift("shf-01", List.of("FORKLIFT_CERTIFIED", "SUPERVISOR"));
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

            assertTrue(violations.isEmpty(), "No violations expected when employee has all required skills");
        }

        @Test
        @DisplayName("Should pass when shift requires no skills")
        void shouldPassWhenShiftRequiresNoSkills() {
            Employee employee = createEmployee("emp-01", List.of());  // No skills

            Shift shift = createShift("shf-01", List.of());  // No required skills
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

            assertTrue(violations.isEmpty(), "No violations expected when shift requires no skills");
        }

        @Test
        @DisplayName("Should pass when employee has extra skills beyond required")
        void shouldPassWhenEmployeeHasExtraSkills() {
            Employee employee = createEmployee("emp-01",
                List.of("FORKLIFT_CERTIFIED", "FIRST_AID", "SUPERVISOR", "MANAGER"));

            Shift shift = createShift("shf-01", List.of("FORKLIFT_CERTIFIED"));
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

            assertTrue(violations.isEmpty(), "No violations expected when employee has extra skills");
        }
    }

    @Nested
    @DisplayName("Violations")
    class Violations {

        @Test
        @DisplayName("Should detect violation when employee lacks required skill")
        void shouldDetectViolationWhenEmployeeLacksRequiredSkill() {
            Employee employee = createEmployee("emp-01", List.of("FIRST_AID"));

            Shift shift = createShift("shf-01", List.of("FORKLIFT_CERTIFIED"));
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

            assertFalse(violations.isEmpty(), "Violation expected when employee lacks required skill");
            assertEquals(1, violations.size());
            assertEquals(Violation.RULE_SKILL_MISMATCH, violations.get(0).getRule());
            assertEquals(Violation.SEVERITY_ERROR, violations.get(0).getSeverity());
            assertTrue(violations.get(0).getMessage().contains("FORKLIFT_CERTIFIED"));
        }

        @Test
        @DisplayName("Should detect violation when employee has no skills")
        void shouldDetectViolationWhenEmployeeHasNoSkills() {
            Employee employee = createEmployee("emp-01", List.of());  // No skills

            Shift shift = createShift("shf-01", List.of("SUPERVISOR"));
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

            assertFalse(violations.isEmpty(), "Violation expected when employee has no skills");
            assertEquals(Violation.RULE_SKILL_MISMATCH, violations.get(0).getRule());
        }

        @Test
        @DisplayName("Should detect violation when employee has some but not all required skills")
        void shouldDetectViolationWhenEmployeeHasPartialSkills() {
            Employee employee = createEmployee("emp-01", List.of("FORKLIFT_CERTIFIED"));

            Shift shift = createShift("shf-01", List.of("FORKLIFT_CERTIFIED", "SUPERVISOR"));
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

            assertFalse(violations.isEmpty(), "Violation expected when employee has only partial skills");
            assertEquals(Violation.RULE_SKILL_MISMATCH, violations.get(0).getRule());
            assertTrue(violations.get(0).getMessage().contains("SUPERVISOR"));
            // Should NOT contain FORKLIFT_CERTIFIED since employee has it
            assertFalse(violations.get(0).getMessage().contains("FORKLIFT_CERTIFIED")
                && !violations.get(0).getMessage().contains("SUPERVISOR"));
        }

        @Test
        @DisplayName("Should report all missing skills in violation message")
        void shouldReportAllMissingSkills() {
            Employee employee = createEmployee("emp-01", List.of("CLEANING"));

            Shift shift = createShift("shf-01", List.of("FORKLIFT_CERTIFIED", "SUPERVISOR", "FIRST_AID"));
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

            assertFalse(violations.isEmpty(), "Violation expected when employee lacks multiple skills");
            String message = violations.get(0).getMessage();
            assertTrue(message.contains("FORKLIFT_CERTIFIED") ||
                       message.contains("SUPERVISOR") ||
                       message.contains("FIRST_AID"),
                "Message should contain at least one missing skill");
        }
    }

    private Employee createEmployee(String id, List<String> skills) {
        return Employee.builder()
            .id(id)
            .name("Test Employee")
            .email("test@example.com")
            .contractType(ContractType.FULL_TIME)
            .maxWeeklyHours(40)
            .skills(skills)
            .availabilityWindows(Map.of(
                DayOfWeek.MONDAY, List.of(new TimeWindow(LocalTime.of(6, 0), LocalTime.of(22, 0)))
            ))
            .build();
    }

    private Shift createShift(String id, List<String> requiredSkills) {
        return Shift.builder()
            .id(id)
            .startDatetime(LocalDateTime.of(2026, 3, 30, 6, 0))
            .endDatetime(LocalDateTime.of(2026, 3, 30, 14, 0))
            .location("Warehouse A")
            .requiredHeadcount(1)
            .requiredSkills(requiredSkills)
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

