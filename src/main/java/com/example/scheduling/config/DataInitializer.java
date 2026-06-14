package com.example.scheduling.config;

import com.example.scheduling.domain.*;
import com.example.scheduling.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

/**
 * Initializes seed data on application startup.
 *
 * <p>This component loads predefined employees, shifts, and schedules into
 * the in-memory repositories when the application starts. The initialization
 * is idempotent - it will not duplicate data if run multiple times.</p>
 *
 * <p>The seed data represents a typical week's schedule for a warehouse
 * operation with various employee skills and shift requirements.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final EmployeeRepository employeeRepository;
    private final ShiftRepository shiftRepository;
    private final ScheduleRepository scheduleRepository;
    private final AssignmentRepository assignmentRepository;

    // Counters for summary logging
    private int employeesLoaded = 0;
    private int shiftsLoaded = 0;
    private int schedulesLoaded = 0;

    @Override
    public void run(ApplicationArguments args) {
        log.info("=== Starting seed data initialization ===");

        try {
            initializeEmployees();
            initializeShifts();
            initializeSchedules();

            log.info("=== Seed data initialization complete ===");
            log.info("Summary: Loaded {} employees, {} shifts, {} schedules",
                employeesLoaded, shiftsLoaded, schedulesLoaded);

        } catch (Exception e) {
            log.error("Failed to initialize seed data", e);
            throw new RuntimeException("Seed data initialization failed", e);
        }
    }

    /**
     * Initializes the 5 seed employees.
     */
    private void initializeEmployees() {
        log.info("Initializing employees...");

        // Employee 1: Alice Johnson
        createEmployeeIfNotExists(Employee.builder()
            .id("emp-01")
            .name("Alice Johnson")
            .email("alice.johnson@example.com")
            .contractType(ContractType.FULL_TIME)
            .maxWeeklyHours(40)
            .skills(List.of("SUPERVISOR", "FIRST_AID"))
            .availabilityWindows(createWeekdayAvailability())
            .build());

        // Employee 2: Bob Smith
        createEmployeeIfNotExists(Employee.builder()
            .id("emp-02")
            .name("Bob Smith")
            .email("bob.smith@example.com")
            .contractType(ContractType.FULL_TIME)
            .maxWeeklyHours(40)
            .skills(List.of("FORKLIFT_CERTIFIED"))
            .availabilityWindows(createWeekdayAvailability())
            .build());

        // Employee 3: Carol White
        createEmployeeIfNotExists(Employee.builder()
            .id("emp-03")
            .name("Carol White")
            .email("carol.white@example.com")
            .contractType(ContractType.PART_TIME)
            .maxWeeklyHours(20)
            .skills(List.of("FIRST_AID"))
            .availabilityWindows(createWeekdayAvailability())
            .build());

        // Employee 4: David Brown
        createEmployeeIfNotExists(Employee.builder()
            .id("emp-04")
            .name("David Brown")
            .email("david.brown@example.com")
            .contractType(ContractType.FULL_TIME)
            .maxWeeklyHours(40)
            .skills(List.of("FORKLIFT_CERTIFIED", "SUPERVISOR"))
            .availabilityWindows(createWeekdayAvailability())
            .build());

        // Employee 5: Eva Martinez
        createEmployeeIfNotExists(Employee.builder()
            .id("emp-05")
            .name("Eva Martinez")
            .email("eva.martinez@example.com")
            .contractType(ContractType.PART_TIME)
            .maxWeeklyHours(20)
            .skills(List.of("FIRST_AID", "FORKLIFT_CERTIFIED"))
            .availabilityWindows(createWeekdayAvailability())
            .build());

        log.info("Employees initialization complete: {} loaded", employeesLoaded);
    }

    /**
     * Initializes the 5 seed shifts for the week of March 30, 2026.
     */
    private void initializeShifts() {
        log.info("Initializing shifts...");

        // Base date: Monday, March 30, 2026
        LocalDate monday = LocalDate.of(2026, 3, 30);
        LocalDate tuesday = LocalDate.of(2026, 3, 31);
        LocalDate wednesday = LocalDate.of(2026, 4, 1);

        // Shift 1: Monday 06:00-14:00, Warehouse A
        createShiftIfNotExists(Shift.builder()
            .id("shf-01")
            .startDatetime(LocalDateTime.of(monday, LocalTime.of(6, 0)))
            .endDatetime(LocalDateTime.of(monday, LocalTime.of(14, 0)))
            .location("Warehouse A")
            .requiredHeadcount(2)
            .requiredSkills(List.of("FORKLIFT_CERTIFIED"))
            .build());

        // Shift 2: Monday 14:00-22:00, Warehouse A
        createShiftIfNotExists(Shift.builder()
            .id("shf-02")
            .startDatetime(LocalDateTime.of(monday, LocalTime.of(14, 0)))
            .endDatetime(LocalDateTime.of(monday, LocalTime.of(22, 0)))
            .location("Warehouse A")
            .requiredHeadcount(2)
            .requiredSkills(List.of("FORKLIFT_CERTIFIED"))
            .build());

        // Shift 3: Monday 08:00-16:00, Office
        createShiftIfNotExists(Shift.builder()
            .id("shf-03")
            .startDatetime(LocalDateTime.of(monday, LocalTime.of(8, 0)))
            .endDatetime(LocalDateTime.of(monday, LocalTime.of(16, 0)))
            .location("Office")
            .requiredHeadcount(1)
            .requiredSkills(List.of("SUPERVISOR"))
            .build());

        // Shift 4: Tuesday 06:00-14:00, Warehouse A
        createShiftIfNotExists(Shift.builder()
            .id("shf-04")
            .startDatetime(LocalDateTime.of(tuesday, LocalTime.of(6, 0)))
            .endDatetime(LocalDateTime.of(tuesday, LocalTime.of(14, 0)))
            .location("Warehouse A")
            .requiredHeadcount(1)
            .requiredSkills(List.of("FORKLIFT_CERTIFIED"))
            .build());

        // Shift 5: Tuesday 22:00 - Wednesday 06:00, Warehouse B (night shift)
        createShiftIfNotExists(Shift.builder()
            .id("shf-05")
            .startDatetime(LocalDateTime.of(tuesday, LocalTime.of(22, 0)))
            .endDatetime(LocalDateTime.of(wednesday, LocalTime.of(6, 0)))
            .location("Warehouse B")
            .requiredHeadcount(2)
            .requiredSkills(List.of("FIRST_AID"))
            .build());

        log.info("Shifts initialization complete: {} loaded", shiftsLoaded);
    }

    /**
     * Initializes the seed schedule containing all shifts.
     */
    private void initializeSchedules() {
        log.info("Initializing schedules...");

        // Schedule: Week 14 Schedule (March 30 - April 5, 2026)
        createScheduleIfNotExists(Schedule.builder()
            .id("sch-01")
            .name("Week 14 Schedule")
            .startDate(LocalDate.of(2026, 3, 30))
            .endDate(LocalDate.of(2026, 4, 5))
            .shiftIds(List.of("shf-01", "shf-02", "shf-03", "shf-04", "shf-05"))
            .build());

        log.info("Schedules initialization complete: {} loaded", schedulesLoaded);
    }

    /**
     * Creates an employee if it doesn't already exist.
     *
     * @param employee the employee to create
     */
    private void createEmployeeIfNotExists(Employee employee) {
        if (employeeRepository.existsById(employee.getId())) {
            log.debug("Employee already exists, skipping: id={}", employee.getId());
            return;
        }

        employeeRepository.save(employee);
        employeesLoaded++;
        log.info("Created employee: id={}, name={}, contract={}, skills={}",
            employee.getId(), employee.getName(),
            employee.getContractType(), employee.getSkills());
    }

    /**
     * Creates a shift if it doesn't already exist.
     *
     * @param shift the shift to create
     */
    private void createShiftIfNotExists(Shift shift) {
        if (shiftRepository.existsById(shift.getId())) {
            log.debug("Shift already exists, skipping: id={}", shift.getId());
            return;
        }

        shiftRepository.save(shift);
        shiftsLoaded++;
        log.info("Created shift: id={}, location={}, time={} to {}, headcount={}, skills={}",
            shift.getId(), shift.getLocation(),
            shift.getStartDatetime(), shift.getEndDatetime(),
            shift.getRequiredHeadcount(), shift.getRequiredSkills());
    }

    /**
     * Creates a schedule if it doesn't already exist.
     *
     * @param schedule the schedule to create
     */
    private void createScheduleIfNotExists(Schedule schedule) {
        if (scheduleRepository.existsById(schedule.getId())) {
            log.debug("Schedule already exists, skipping: id={}", schedule.getId());
            return;
        }

        scheduleRepository.save(schedule);
        schedulesLoaded++;
        log.info("Created schedule: id={}, name={}, period={} to {}, shifts={}",
            schedule.getId(), schedule.getName(),
            schedule.getStartDate(), schedule.getEndDate(),
            schedule.getShiftIds());
    }

    /**
     * Creates the standard weekday availability map (Monday-Friday, 06:00-22:00).
     *
     * @return a map of day of week to availability time windows
     */
    private Map<DayOfWeek, List<TimeWindow>> createWeekdayAvailability() {
        Map<DayOfWeek, List<TimeWindow>> availability = new EnumMap<>(DayOfWeek.class);
        TimeWindow standardWindow = TimeWindow.of(LocalTime.of(6, 0), LocalTime.of(22, 0));

        // Monday through Friday
        availability.put(DayOfWeek.MONDAY, List.of(standardWindow));
        availability.put(DayOfWeek.TUESDAY, List.of(standardWindow));
        availability.put(DayOfWeek.WEDNESDAY, List.of(standardWindow));
        availability.put(DayOfWeek.THURSDAY, List.of(standardWindow));
        availability.put(DayOfWeek.FRIDAY, List.of(standardWindow));

        return availability;
    }

    /**
     * Creates availability for all 7 days of the week.
     *
     * @param startTime the start time each day
     * @param endTime the end time each day
     * @return a map of day of week to availability time windows
     */
    @SuppressWarnings("unused")
    private Map<DayOfWeek, List<TimeWindow>> createAllWeekAvailability(
            LocalTime startTime, LocalTime endTime) {
        Map<DayOfWeek, List<TimeWindow>> availability = new EnumMap<>(DayOfWeek.class);
        TimeWindow window = TimeWindow.of(startTime, endTime);

        for (DayOfWeek day : DayOfWeek.values()) {
            availability.put(day, List.of(window));
        }

        return availability;
    }

    /**
     * Creates availability for specific days of the week.
     *
     * @param days the days to be available
     * @param startTime the start time each day
     * @param endTime the end time each day
     * @return a map of day of week to availability time windows
     */
    @SuppressWarnings("unused")
    private Map<DayOfWeek, List<TimeWindow>> createCustomAvailability(
            List<DayOfWeek> days, LocalTime startTime, LocalTime endTime) {
        Map<DayOfWeek, List<TimeWindow>> availability = new EnumMap<>(DayOfWeek.class);
        TimeWindow window = TimeWindow.of(startTime, endTime);

        for (DayOfWeek day : days) {
            availability.put(day, List.of(window));
        }

        return availability;
    }
}

