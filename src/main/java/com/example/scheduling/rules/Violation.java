package com.example.scheduling.rules;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Represents a business rule violation detected during schedule validation.
 *
 * <p>A violation contains information about which rule was violated, its severity,
 * a human-readable message, and references to affected entities.</p>
 *
 * <p>This class is immutable and thread-safe.</p>
 *
 * <h3>Severity Levels:</h3>
 * <ul>
 *   <li><b>ERROR</b> - A hard rule violation that must be resolved (e.g., overlap, rest violation)</li>
 *   <li><b>WARNING</b> - A coverage concern that should be reviewed (e.g., understaffed)</li>
 * </ul>
 *
 * <h3>Rule Types:</h3>
 * <ul>
 *   <li>OVERLAP - Employee assigned to overlapping shifts</li>
 *   <li>REST_VIOLATION - Less than 11 hours rest between shifts</li>
 *   <li>WEEKLY_HOURS_EXCEEDED - Employee exceeds weekly hour limit</li>
 *   <li>SKILL_MISMATCH - Employee lacks required skills</li>
 *   <li>UNDERSTAFFED - Shift has fewer than required employees</li>
 *   <li>AVAILABILITY_VIOLATION - Shift outside employee's availability</li>
 * </ul>
 */
@Getter
@ToString
public class Violation {

    // Rule type constants
    public static final String RULE_OVERLAP = "OVERLAP";
    public static final String RULE_REST_VIOLATION = "REST_VIOLATION";
    public static final String RULE_WEEKLY_HOURS_EXCEEDED = "WEEKLY_HOURS_EXCEEDED";
    public static final String RULE_SKILL_MISMATCH = "SKILL_MISMATCH";
    public static final String RULE_UNDERSTAFFED = "UNDERSTAFFED";
    public static final String RULE_AVAILABILITY_VIOLATION = "AVAILABILITY_VIOLATION";

    // Severity constants
    public static final String SEVERITY_ERROR = "ERROR";
    public static final String SEVERITY_WARNING = "WARNING";

    private final String rule;
    private final String severity;
    private final String message;
    private final String affectedEmployeeId;
    private final List<String> affectedShiftIds;

    /**
     * Creates a new Violation with the specified properties.
     *
     * @param rule the rule that was violated
     * @param severity the severity level (ERROR or WARNING)
     * @param message a human-readable description of the violation
     * @param affectedEmployeeId the ID of the affected employee (nullable)
     * @param affectedShiftIds the IDs of affected shifts (never null)
     */
    @Builder
    public Violation(
            String rule,
            String severity,
            String message,
            String affectedEmployeeId,
            List<String> affectedShiftIds
    ) {
        Objects.requireNonNull(rule, "rule must not be null");
        Objects.requireNonNull(severity, "severity must not be null");
        Objects.requireNonNull(message, "message must not be null");

        this.rule = rule;
        this.severity = severity;
        this.message = message;
        this.affectedEmployeeId = affectedEmployeeId;
        this.affectedShiftIds = affectedShiftIds == null
            ? Collections.emptyList()
            : List.copyOf(affectedShiftIds);
    }

    /**
     * Checks if this violation is an error (hard constraint violation).
     *
     * @return true if severity is ERROR
     */
    public boolean isError() {
        return SEVERITY_ERROR.equals(severity);
    }

    /**
     * Checks if this violation is a warning (soft constraint violation).
     *
     * @return true if severity is WARNING
     */
    public boolean isWarning() {
        return SEVERITY_WARNING.equals(severity);
    }

    // ==================== Static Factory Methods ====================

    /**
     * Creates an OVERLAP violation when an employee is assigned to overlapping shifts.
     *
     * @param employeeId the employee ID
     * @param employeeName the employee name for the message
     * @param shiftId1 the first overlapping shift ID
     * @param shiftId2 the second overlapping shift ID
     * @param date the date of the overlap
     * @return a new Violation
     */
    public static Violation overlap(String employeeId, String employeeName,
            String shiftId1, String shiftId2, String date) {
        return Violation.builder()
            .rule(RULE_OVERLAP)
            .severity(SEVERITY_ERROR)
            .message(String.format("%s is assigned to overlapping shifts on %s", employeeName, date))
            .affectedEmployeeId(employeeId)
            .affectedShiftIds(List.of(shiftId1, shiftId2))
            .build();
    }

    /**
     * Creates a REST_VIOLATION when an employee doesn't have enough rest between shifts.
     *
     * @param employeeId the employee ID
     * @param employeeName the employee name for the message
     * @param previousShiftId the ID of the previous shift
     * @param nextShiftId the ID of the next shift
     * @param actualRestHours the actual rest hours between shifts
     * @return a new Violation
     */
    public static Violation restViolation(String employeeId, String employeeName,
            String previousShiftId, String nextShiftId, double actualRestHours) {
        return Violation.builder()
            .rule(RULE_REST_VIOLATION)
            .severity(SEVERITY_ERROR)
            .message(String.format("%s has only %.1f hours rest before shift %s (minimum 11 hours required)",
                employeeName, actualRestHours, nextShiftId))
            .affectedEmployeeId(employeeId)
            .affectedShiftIds(List.of(previousShiftId, nextShiftId))
            .build();
    }

    /**
     * Creates a WEEKLY_HOURS_EXCEEDED violation when an employee exceeds their weekly limit.
     *
     * @param employeeId the employee ID
     * @param employeeName the employee name for the message
     * @param shiftId the shift that would cause the violation
     * @param totalHours the total hours including the new shift
     * @param maxHours the employee's maximum weekly hours
     * @return a new Violation
     */
    public static Violation weeklyHoursExceeded(String employeeId, String employeeName,
            String shiftId, double totalHours, int maxHours) {
        return Violation.builder()
            .rule(RULE_WEEKLY_HOURS_EXCEEDED)
            .severity(SEVERITY_ERROR)
            .message(String.format("%s would have %.1f hours in a 7-day period (max %d hours allowed)",
                employeeName, totalHours, maxHours))
            .affectedEmployeeId(employeeId)
            .affectedShiftIds(List.of(shiftId))
            .build();
    }

    /**
     * Creates a SKILL_MISMATCH violation when an employee lacks required skills.
     *
     * @param employeeId the employee ID
     * @param employeeName the employee name for the message
     * @param shiftId the shift ID
     * @param missingSkills the skills the employee is missing
     * @return a new Violation
     */
    public static Violation skillMismatch(String employeeId, String employeeName,
            String shiftId, List<String> missingSkills) {
        return Violation.builder()
            .rule(RULE_SKILL_MISMATCH)
            .severity(SEVERITY_ERROR)
            .message(String.format("%s lacks required skills for shift %s: %s",
                employeeName, shiftId, String.join(", ", missingSkills)))
            .affectedEmployeeId(employeeId)
            .affectedShiftIds(List.of(shiftId))
            .build();
    }

    /**
     * Creates an UNDERSTAFFED violation when a shift has insufficient employees.
     *
     * @param shiftId the shift ID
     * @param requiredCount the required headcount
     * @param actualCount the actual number of employees assigned
     * @return a new Violation
     */
    public static Violation understaffed(String shiftId, int requiredCount, int actualCount) {
        return Violation.builder()
            .rule(RULE_UNDERSTAFFED)
            .severity(SEVERITY_WARNING)
            .message(String.format("Shift %s requires %d employees but only %d are assigned",
                shiftId, requiredCount, actualCount))
            .affectedEmployeeId(null)
            .affectedShiftIds(List.of(shiftId))
            .build();
    }

    /**
     * Creates an AVAILABILITY_VIOLATION when a shift is outside employee availability.
     *
     * @param employeeId the employee ID
     * @param employeeName the employee name for the message
     * @param shiftId the shift ID
     * @param reason the reason for the violation (e.g., "not available on Saturday")
     * @return a new Violation
     */
    public static Violation availabilityViolation(String employeeId, String employeeName,
            String shiftId, String reason) {
        return Violation.builder()
            .rule(RULE_AVAILABILITY_VIOLATION)
            .severity(SEVERITY_ERROR)
            .message(String.format("%s %s", employeeName, reason))
            .affectedEmployeeId(employeeId)
            .affectedShiftIds(List.of(shiftId))
            .build();
    }
}

