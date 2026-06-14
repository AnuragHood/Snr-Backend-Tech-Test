package com.example.scheduling.controller;

import com.example.scheduling.domain.Employee;
import com.example.scheduling.domain.Shift;
import com.example.scheduling.dto.request.CreateEmployeeRequest;
import com.example.scheduling.dto.response.EmployeeResponse;
import com.example.scheduling.dto.response.ShiftResponse;
import com.example.scheduling.service.EmployeeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/**
 * REST controller for managing employees.
 *
 * <p>Provides endpoints for creating and retrieving employees,
 * as well as querying an employee's assigned shifts for a specific week.</p>
 *
 * <h3>Endpoints:</h3>
 * <ul>
 *   <li>POST /employees - Create a new employee</li>
 *   <li>GET /employees/{id} - Get employee by ID</li>
 *   <li>GET /employees - Get all employees</li>
 *   <li>GET /employees/{id}/schedule?week=2026-W14 - Get employee's shifts for a week</li>
 * </ul>
 */
@Slf4j
@RestController
@RequestMapping("/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    /**
     * Creates a new employee.
     *
     * @param request the employee creation request
     * @return 201 Created with the created employee
     *
     * @apiNote Example request:
     * <pre>
     * POST /employees
     * {
     *   "name": "John Doe",
     *   "email": "john.doe@example.com",
     *   "contractType": "FULL_TIME",
     *   "maxWeeklyHours": 40,
     *   "skills": ["FORKLIFT_CERTIFIED", "FIRST_AID"],
     *   "availabilityWindows": {
     *     "MONDAY": [{"startTime": "06:00", "endTime": "22:00"}],
     *     "TUESDAY": [{"startTime": "06:00", "endTime": "22:00"}]
     *   }
     * }
     * </pre>
     */
    @PostMapping
    public ResponseEntity<EmployeeResponse> createEmployee(
            @Valid @RequestBody CreateEmployeeRequest request) {
        log.info("Creating employee: {}", request.getName());

        Employee employee = employeeService.createEmployee(request);
        EmployeeResponse response = EmployeeResponse.fromEntity(employee);

        log.info("Created employee with ID: {}", employee.getId());

        return ResponseEntity
                .created(URI.create("/employees/" + employee.getId()))
                .body(response);
    }

    /**
     * Retrieves an employee by ID.
     *
     * @param id the employee ID
     * @return 200 OK with the employee, or 404 Not Found
     *
     * @apiNote Example: GET /employees/emp-01
     */
    @GetMapping("/{id}")
    public ResponseEntity<EmployeeResponse> getEmployee(@PathVariable String id) {
        log.debug("Getting employee: {}", id);

        Employee employee = employeeService.getEmployee(id);
        return ResponseEntity.ok(EmployeeResponse.fromEntity(employee));
    }

    /**
     * Retrieves all employees.
     *
     * @return 200 OK with list of all employees
     *
     * @apiNote Example: GET /employees
     */
    @GetMapping
    public ResponseEntity<List<EmployeeResponse>> getAllEmployees() {
        log.debug("Getting all employees");

        List<EmployeeResponse> employees = employeeService.getAllEmployees().stream()
                .map(EmployeeResponse::fromEntity)
                .toList();

        return ResponseEntity.ok(employees);
    }

    /**
     * Retrieves an employee's assigned shifts for a specific ISO week.
     *
     * @param id the employee ID
     * @param week the ISO week in format "YYYY-Www" (e.g., "2026-W14")
     * @return 200 OK with list of assigned shifts for that week
     *
     * @apiNote Example: GET /employees/emp-01/schedule?week=2026-W14
     *
     * <p>Returns shifts where:</p>
     * <ul>
     *   <li>The employee is assigned to the shift</li>
     *   <li>The shift falls within the specified ISO week</li>
     * </ul>
     */
    @GetMapping("/{id}/schedule")
    public ResponseEntity<List<ShiftResponse>> getEmployeeSchedule(
            @PathVariable String id,
            @RequestParam String week) {
        log.info("Getting schedule for employee {} for week {}", id, week);

        List<Shift> shifts = employeeService.getEmployeeSchedule(id, week);
        List<ShiftResponse> response = shifts.stream()
                .map(ShiftResponse::fromEntity)
                .toList();

        log.debug("Found {} shifts for employee {} in week {}", response.size(), id, week);

        return ResponseEntity.ok(response);
    }
}

