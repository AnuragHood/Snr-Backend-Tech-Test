package com.example.scheduling.service;

import com.example.scheduling.domain.*;
import com.example.scheduling.dto.request.CreateScheduleRequest;
import com.example.scheduling.dto.response.ConflictResponse;
import com.example.scheduling.dto.response.ScheduleResponse;
import com.example.scheduling.exception.*;
import com.example.scheduling.repository.*;
import com.example.scheduling.rules.RuleContext;
import com.example.scheduling.rules.RuleEngine;
import com.example.scheduling.rules.Violation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for managing schedule operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ScheduleService {

    private final ScheduleRepository scheduleRepository;
    private final ShiftRepository shiftRepository;
    private final AssignmentRepository assignmentRepository;
    private final EmployeeRepository employeeRepository;
    private final RuleEngine ruleEngine;

    public Schedule createSchedule(CreateScheduleRequest request) {
        log.info("Creating schedule: name={}", request.getName());

        List<String> validShiftIds = new ArrayList<>();
        if (request.getShiftIds() != null) {
            for (String shiftId : request.getShiftIds()) {
                if (!shiftRepository.existsById(shiftId)) {
                    throw new ShiftNotFoundException(shiftId);
                }
                validShiftIds.add(shiftId);
            }
        }

        Schedule schedule = Schedule.builder()
            .name(request.getName())
            .startDate(request.getStartDate())
            .endDate(request.getEndDate())
            .shiftIds(validShiftIds)
            .build();

        Schedule saved = scheduleRepository.save(schedule);
        log.info("Schedule created: id={}", saved.getId());
        return saved;
    }

    public ScheduleResponse getSchedule(String id) {
        Schedule schedule = scheduleRepository.findById(id)
            .orElseThrow(() -> new ScheduleNotFoundException(id));

        List<Shift> shifts = shiftRepository.findAllByIdIn(schedule.getShiftIds());
        List<Assignment> assignments = assignmentRepository.findByScheduleId(id);

        return ScheduleResponse.fromEntity(schedule, shifts, assignments);
    }

    public Schedule getScheduleEntity(String id) {
        return scheduleRepository.findById(id)
            .orElseThrow(() -> new ScheduleNotFoundException(id));
    }

    public List<ScheduleResponse> getAllSchedules() {
        return scheduleRepository.findAll().stream()
            .map(schedule -> {
                List<Shift> shifts = shiftRepository.findAllByIdIn(schedule.getShiftIds());
                List<Assignment> assignments = assignmentRepository.findByScheduleId(schedule.getId());
                return ScheduleResponse.fromEntity(schedule, shifts, assignments);
            })
            .collect(Collectors.toList());
    }

    public Assignment assignEmployee(String scheduleId, String employeeId, String shiftId) {
        log.info("Assigning employee {} to shift {} in schedule {}", employeeId, shiftId, scheduleId);

        Schedule schedule = scheduleRepository.findById(scheduleId)
            .orElseThrow(() -> new ScheduleNotFoundException(scheduleId));
        Employee employee = employeeRepository.findById(employeeId)
            .orElseThrow(() -> new EmployeeNotFoundException(employeeId));
        Shift shift = shiftRepository.findById(shiftId)
            .orElseThrow(() -> new ShiftNotFoundException(shiftId));

        if (!schedule.containsShift(shiftId)) {
            throw new IllegalArgumentException("Shift " + shiftId + " does not belong to schedule " + scheduleId);
        }

        if (assignmentRepository.existsByScheduleIdAndEmployeeIdAndShiftId(scheduleId, employeeId, shiftId)) {
            throw DuplicateEntityException.duplicateAssignment(employeeId, shiftId);
        }

        Assignment assignment = Assignment.builder()
            .employeeId(employeeId)
            .shiftId(shiftId)
            .scheduleId(scheduleId)
            .build();

        List<Assignment> allAssignments = new ArrayList<>(assignmentRepository.findByScheduleId(scheduleId));
        allAssignments.add(assignment);
        List<Shift> allShifts = shiftRepository.findAllByIdIn(schedule.getShiftIds());

        RuleContext context = RuleContext.builder()
            .assignment(assignment)
            .employee(employee)
            .shift(shift)
            .schedule(schedule)
            .allScheduleAssignments(allAssignments)
            .allScheduleShifts(allShifts)
            .build();

        List<Violation> violations = ruleEngine.evaluateAssignment(context);
        List<Violation> errors = violations.stream().filter(Violation::isError).collect(Collectors.toList());

        if (!errors.isEmpty()) {
            throw new RuleViolationException(errors);
        }

        Assignment saved = assignmentRepository.save(assignment);
        log.info("Assignment created: id={}", saved.getId());
        return saved;
    }

    public void removeAssignment(String scheduleId, String employeeId, String shiftId) {
        log.info("Removing assignment: schedule={}, employee={}, shift={}", scheduleId, employeeId, shiftId);

        Assignment assignment = assignmentRepository
            .findByScheduleIdAndEmployeeIdAndShiftId(scheduleId, employeeId, shiftId)
            .orElseThrow(() -> new AssignmentNotFoundException(scheduleId, employeeId, shiftId));

        assignmentRepository.deleteById(assignment.getId());
    }

    public ConflictResponse getConflicts(String scheduleId) {
        log.info("Evaluating conflicts for schedule: {}", scheduleId);

        if (!scheduleRepository.existsById(scheduleId)) {
            throw new ScheduleNotFoundException(scheduleId);
        }

        List<Violation> violations = ruleEngine.evaluateSchedule(scheduleId);
        return ConflictResponse.fromViolations(scheduleId, violations);
    }

    public List<Assignment> getAssignments(String scheduleId) {
        return assignmentRepository.findByScheduleId(scheduleId);
    }
}

