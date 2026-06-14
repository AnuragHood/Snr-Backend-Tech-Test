package com.example.scheduling.domain;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Represents an employee in the shift scheduling system.
 *
 * <p>An employee has skills, availability windows, and contract constraints
 * that determine which shifts they can be assigned to.</p>
 *
 * <p>This class enforces validation on all inputs and maintains immutability
 * for collections to ensure thread safety.</p>
 */
@Getter
@ToString(exclude = {"email"}) // Exclude email for privacy in logs
public class Employee {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    private final String id;
    private final String name;
    private final String email;
    private final ContractType contractType;
    private final int maxWeeklyHours;
    private final List<String> skills;
    private final Map<DayOfWeek, List<TimeWindow>> availabilityWindows;

    /**
     * Creates a new Employee with full validation.
     *
     * @param id unique identifier (generated if null)
     * @param name employee name (required)
     * @param email employee email (required, must be valid format)
     * @param contractType contract type (required)
     * @param maxWeeklyHours maximum hours per week (must be positive)
     * @param skills list of skills (can be null/empty)
     * @param availabilityWindows availability by day of week (can be null/empty)
     * @throws IllegalArgumentException if validation fails
     */
    @Builder
    public Employee(
            String id,
            String name,
            String email,
            ContractType contractType,
            int maxWeeklyHours,
            List<String> skills,
            Map<DayOfWeek, List<TimeWindow>> availabilityWindows
    ) {
        // Generate ID if not provided
        this.id = (id == null || id.isBlank()) ? UUID.randomUUID().toString() : id;

        // Validate name
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be null or blank");
        }
        this.name = name.trim();

        // Validate email
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("email must not be null or blank");
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new IllegalArgumentException("email must be a valid email address: " + email);
        }
        this.email = email.toLowerCase().trim();

        // Validate contract type
        if (contractType == null) {
            throw new IllegalArgumentException("contractType must not be null");
        }
        this.contractType = contractType;

        // Validate max weekly hours
        if (maxWeeklyHours <= 0) {
            throw new IllegalArgumentException("maxWeeklyHours must be positive: " + maxWeeklyHours);
        }
        this.maxWeeklyHours = maxWeeklyHours;

        // Defensive copy of skills
        this.skills = skills == null
            ? Collections.emptyList()
            : List.copyOf(skills);

        // Defensive copy of availability windows
        if (availabilityWindows == null || availabilityWindows.isEmpty()) {
            this.availabilityWindows = Collections.emptyMap();
        } else {
            Map<DayOfWeek, List<TimeWindow>> copy = new EnumMap<>(DayOfWeek.class);
            for (Map.Entry<DayOfWeek, List<TimeWindow>> entry : availabilityWindows.entrySet()) {
                if (entry.getValue() != null && !entry.getValue().isEmpty()) {
                    copy.put(entry.getKey(), List.copyOf(entry.getValue()));
                }
            }
            this.availabilityWindows = Collections.unmodifiableMap(copy);
        }
    }

    /**
     * Checks if the employee has a specific skill.
     *
     * @param skill the skill to check for
     * @return true if the employee has the skill
     */
    public boolean hasSkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return false;
        }
        return skills.stream()
            .anyMatch(s -> s.equalsIgnoreCase(skill.trim()));
    }

    /**
     * Checks if the employee has all the specified skills.
     *
     * @param requiredSkills the skills required
     * @return true if the employee has all required skills
     */
    public boolean hasAllSkills(List<String> requiredSkills) {
        if (requiredSkills == null || requiredSkills.isEmpty()) {
            return true; // No skills required means everyone qualifies
        }
        return requiredSkills.stream().allMatch(this::hasSkill);
    }

    /**
     * Checks if the employee is available at a specific date/time for a given duration.
     *
     * <p>The shift must fall entirely within the employee's availability window
     * for that day of the week.</p>
     *
     * @param dateTime the start date/time of the shift
     * @param shiftDuration the duration of the shift
     * @return true if the employee is available for the entire shift
     */
    public boolean isAvailableAt(LocalDateTime dateTime, Duration shiftDuration) {
        if (dateTime == null || shiftDuration == null) {
            return false;
        }

        DayOfWeek dayOfWeek = dateTime.getDayOfWeek();
        List<TimeWindow> windows = availabilityWindows.get(dayOfWeek);

        if (windows == null || windows.isEmpty()) {
            return false; // Not available on this day
        }

        LocalTime shiftStart = dateTime.toLocalTime();
        LocalTime shiftEnd = shiftStart.plus(shiftDuration);

        // Check if the shift fits within any availability window
        return windows.stream()
            .anyMatch(window -> window.containsRange(shiftStart, shiftEnd));
    }

    /**
     * Checks if the employee is available for a shift that spans the given time range.
     *
     * @param startDateTime the start of the shift
     * @param endDateTime the end of the shift
     * @return true if available for the entire shift
     */
    public boolean isAvailableForShift(LocalDateTime startDateTime, LocalDateTime endDateTime) {
        if (startDateTime == null || endDateTime == null) {
            return false;
        }

        // If shift spans multiple days, check each day
        LocalDateTime current = startDateTime;
        while (!current.toLocalDate().isAfter(endDateTime.toLocalDate())) {
            DayOfWeek dayOfWeek = current.getDayOfWeek();
            List<TimeWindow> windows = availabilityWindows.get(dayOfWeek);

            if (windows == null || windows.isEmpty()) {
                return false; // Not available on this day
            }

            // Determine the time range to check for this day
            LocalTime dayStart = current.toLocalDate().equals(startDateTime.toLocalDate())
                ? startDateTime.toLocalTime()
                : LocalTime.MIN;
            LocalTime dayEnd = current.toLocalDate().equals(endDateTime.toLocalDate())
                ? endDateTime.toLocalTime()
                : LocalTime.MAX;

            // Check if the day's portion fits within any availability window
            final LocalTime finalDayStart = dayStart;
            final LocalTime finalDayEnd = dayEnd;

            boolean availableThisDay = windows.stream()
                .anyMatch(window -> window.containsRange(finalDayStart, finalDayEnd));

            if (!availableThisDay) {
                return false;
            }

            current = current.plusDays(1).toLocalDate().atStartOfDay();
        }

        return true;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Employee employee = (Employee) o;
        return Objects.equals(id, employee.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}

