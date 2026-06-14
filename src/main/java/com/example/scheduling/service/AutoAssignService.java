package com.example.scheduling.service;

import com.example.scheduling.domain.*;
import com.example.scheduling.dto.response.ScheduleResponse;
import com.example.scheduling.exception.ScheduleNotFoundException;
import com.example.scheduling.repository.*;
import com.example.scheduling.rules.RuleContext;
import com.example.scheduling.rules.RuleEngine;
import com.example.scheduling.rules.Violation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for automatically assigning employees to shifts.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AutoAssignService {

    private final ScheduleRepository scheduleRepository;
    private final ShiftRepository shiftRepository;
    private final AssignmentRepository assignmentRepository;
    private final EmployeeRepository employeeRepository;
    private final RuleEngine ruleEngine;

    public ScheduleResponse autoAssign(String scheduleId) {
        log.info("Starting auto-assign for schedule: {}", scheduleId);
        long startTime = System.currentTimeMillis();

        Schedule schedule = scheduleRepository.findById(scheduleId)
            .orElseThrow(() -> new ScheduleNotFoundException(scheduleId));

        List<Shift> allShifts = shiftRepository.findAllByIdIn(schedule.getShiftIds());
        List<Assignment> allAssignments = new ArrayList<>(assignmentRepository.findByScheduleId(scheduleId));
        List<Employee> allEmployees = employeeRepository.findAll();

        List<ShiftState> understaffed = findUnderstaffedShifts(allShifts, allAssignments);

        if (understaffed.isEmpty()) {
            log.info("No understaffed shifts found");
            return ScheduleResponse.fromEntity(schedule, allShifts, allAssignments);
        }

        log.info("Found {} understaffed shifts", understaffed.size());
        int totalAssigned = 0;

        for (ShiftState state : understaffed) {
            Shift shift = state.shift;
            int needed = state.getNeededCount();

            List<Employee> eligible = findEligibleEmployees(shift, allAssignments, allEmployees);

            int assigned = 0;
            for (Employee emp : eligible) {
                if (assigned >= needed) break;

                if (canAssign(emp, shift, schedule, allAssignments, allShifts)) {
                    Assignment assignment = Assignment.builder()
                        .employeeId(emp.getId())
                        .shiftId(shift.getId())
                        .scheduleId(scheduleId)
                        .build();

                    Assignment saved = assignmentRepository.save(assignment);
                    allAssignments.add(saved);
                    assigned++;
                    totalAssigned++;
                    log.info("Auto-assigned {} to shift {}", emp.getId(), shift.getId());
                }
            }
        }

        long duration = System.currentTimeMillis() - startTime;
        log.info("Auto-assign completed in {}ms: {} assignments", duration, totalAssigned);

        return ScheduleResponse.fromEntity(schedule, allShifts, allAssignments);
    }

    private List<ShiftState> findUnderstaffedShifts(List<Shift> shifts, List<Assignment> assignments) {
        return shifts.stream()
            .map(s -> new ShiftState(s, (int) assignments.stream()
                .filter(a -> a.getShiftId().equals(s.getId())).count()))
            .filter(ShiftState::isUnderstaffed)
            .sorted(Comparator.comparingInt(ShiftState::getNeededCount).reversed())
            .collect(Collectors.toList());
    }

    private List<Employee> findEligibleEmployees(Shift shift, List<Assignment> assignments, List<Employee> employees) {
        Set<String> alreadyAssigned = assignments.stream()
            .filter(a -> a.getShiftId().equals(shift.getId()))
            .map(Assignment::getEmployeeId)
            .collect(Collectors.toSet());

        return employees.stream()
            .filter(e -> !alreadyAssigned.contains(e.getId()))
            .filter(e -> e.hasAllSkills(shift.getRequiredSkills()))
            .filter(e -> isAvailable(e, shift))
            .sorted(Comparator.comparingInt(e -> countAssignments(e, assignments)))
            .collect(Collectors.toList());
    }

    private boolean isAvailable(Employee emp, Shift shift) {
        var windows = emp.getAvailabilityWindows().get(shift.getDayOfWeek());
        if (windows == null || windows.isEmpty()) return false;

        var start = shift.getStartDatetime().toLocalTime();
        var end = shift.getEndDatetime().toLocalTime();

        if (shift.getStartDatetime().toLocalDate().equals(shift.getEndDatetime().toLocalDate())) {
            return windows.stream().anyMatch(w -> w.containsRange(start, end));
        }
        return windows.stream().anyMatch(w -> !start.isBefore(w.startTime()));
    }

    private int countAssignments(Employee emp, List<Assignment> assignments) {
        return (int) assignments.stream().filter(a -> a.getEmployeeId().equals(emp.getId())).count();
    }

    private boolean canAssign(Employee emp, Shift shift, Schedule schedule,
                              List<Assignment> assignments, List<Shift> shifts) {
        Assignment temp = Assignment.builder()
            .employeeId(emp.getId())
            .shiftId(shift.getId())
            .scheduleId(schedule.getId())
            .build();

        List<Assignment> withTemp = new ArrayList<>(assignments);
        withTemp.add(temp);

        RuleContext ctx = RuleContext.builder()
            .assignment(temp)
            .employee(emp)
            .shift(shift)
            .schedule(schedule)
            .allScheduleAssignments(withTemp)
            .allScheduleShifts(shifts)
            .build();

        return ruleEngine.evaluateAssignment(ctx).stream().noneMatch(Violation::isError);
    }

    private static class ShiftState {
        final Shift shift;
        final int current;

        ShiftState(Shift shift, int current) {
            this.shift = shift;
            this.current = current;
        }

        boolean isUnderstaffed() { return current < shift.getRequiredHeadcount(); }
        int getNeededCount() { return shift.getRequiredHeadcount() - current; }
    }
}

