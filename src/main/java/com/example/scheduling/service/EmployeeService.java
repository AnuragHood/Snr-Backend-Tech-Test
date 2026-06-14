package com.example.scheduling.service;

import com.example.scheduling.domain.*;
import com.example.scheduling.dto.request.CreateEmployeeRequest;
import com.example.scheduling.exception.DuplicateEntityException;
import com.example.scheduling.exception.EmployeeNotFoundException;
import com.example.scheduling.repository.AssignmentRepository;
import com.example.scheduling.repository.EmployeeRepository;
import com.example.scheduling.repository.ShiftRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.WeekFields;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for managing employee operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final AssignmentRepository assignmentRepository;
    private final ShiftRepository shiftRepository;

    public Employee createEmployee(CreateEmployeeRequest request) {
        log.info("Creating employee: name={}, email={}", request.getName(), request.getEmail());

        if (employeeRepository.existsByEmail(request.getEmail())) {
            throw DuplicateEntityException.duplicateEmail(request.getEmail());
        }

        Map<DayOfWeek, List<TimeWindow>> availability = convertAvailability(request.getAvailabilityWindows());

        Employee employee = Employee.builder()
            .name(request.getName())
            .email(request.getEmail())
            .contractType(request.getContractType())
            .maxWeeklyHours(request.getMaxWeeklyHours())
            .skills(request.getSkills())
            .availabilityWindows(availability)
            .build();

        Employee saved = employeeRepository.save(employee);
        log.info("Employee created: id={}", saved.getId());
        return saved;
    }

    public Employee getEmployee(String id) {
        return employeeRepository.findById(id)
            .orElseThrow(() -> new EmployeeNotFoundException(id));
    }

    public List<Employee> getAllEmployees() {
        return employeeRepository.findAll();
    }

    public List<Shift> getEmployeeSchedule(String employeeId, String weekParam) {
        log.info("Getting schedule for employee={}, week={}", employeeId, weekParam);

        if (!employeeRepository.existsById(employeeId)) {
            throw new EmployeeNotFoundException(employeeId);
        }

        LocalDate[] weekRange = parseWeekParam(weekParam);
        List<Assignment> assignments = assignmentRepository.findByEmployeeId(employeeId);

        if (assignments.isEmpty()) {
            return Collections.emptyList();
        }

        List<String> shiftIds = assignments.stream()
            .map(Assignment::getShiftId)
            .collect(Collectors.toList());

        return shiftRepository.findAllByIdIn(shiftIds).stream()
            .filter(shift -> isShiftInWeek(shift, weekRange[0], weekRange[1]))
            .sorted(Comparator.comparing(Shift::getStartDatetime))
            .collect(Collectors.toList());
    }

    private LocalDate[] parseWeekParam(String weekParam) {
        if (weekParam == null || weekParam.isBlank()) {
            LocalDate today = LocalDate.now();
            WeekFields wf = WeekFields.ISO;
            LocalDate start = today.with(wf.dayOfWeek(), 1);
            return new LocalDate[]{start, start.plusDays(6)};
        }
        try {
            String[] parts = weekParam.split("-W");
            int year = Integer.parseInt(parts[0]);
            int week = Integer.parseInt(parts[1]);
            WeekFields wf = WeekFields.ISO;
            LocalDate start = LocalDate.of(year, 1, 1)
                .with(wf.weekOfWeekBasedYear(), week)
                .with(wf.dayOfWeek(), 1);
            return new LocalDate[]{start, start.plusDays(6)};
        } catch (Exception e) {
            LocalDate today = LocalDate.now();
            WeekFields wf = WeekFields.ISO;
            LocalDate start = today.with(wf.dayOfWeek(), 1);
            return new LocalDate[]{start, start.plusDays(6)};
        }
    }

    private boolean isShiftInWeek(Shift shift, LocalDate weekStart, LocalDate weekEnd) {
        LocalDate shiftDate = shift.getStartDatetime().toLocalDate();
        return !shiftDate.isBefore(weekStart) && !shiftDate.isAfter(weekEnd);
    }

    private Map<DayOfWeek, List<TimeWindow>> convertAvailability(
            Map<DayOfWeek, List<CreateEmployeeRequest.TimeWindowDto>> dtoWindows) {
        if (dtoWindows == null || dtoWindows.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<DayOfWeek, List<TimeWindow>> result = new EnumMap<>(DayOfWeek.class);
        for (var entry : dtoWindows.entrySet()) {
            if (entry.getValue() != null && !entry.getValue().isEmpty()) {
                List<TimeWindow> windows = entry.getValue().stream()
                    .map(CreateEmployeeRequest.TimeWindowDto::toTimeWindow)
                    .collect(Collectors.toList());
                result.put(entry.getKey(), windows);
            }
        }
        return result;
    }
}

