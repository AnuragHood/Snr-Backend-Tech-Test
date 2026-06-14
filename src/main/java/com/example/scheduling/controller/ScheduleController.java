package com.example.scheduling.controller;

import com.example.scheduling.domain.Assignment;
import com.example.scheduling.domain.Schedule;
import com.example.scheduling.dto.request.AssignmentRequest;
import com.example.scheduling.dto.request.CreateScheduleRequest;
import com.example.scheduling.dto.response.AssignmentResponse;
import com.example.scheduling.dto.response.ConflictResponse;
import com.example.scheduling.dto.response.ScheduleResponse;
import com.example.scheduling.service.AutoAssignService;
import com.example.scheduling.service.ScheduleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/**
 * REST controller for managing schedules and assignments.
 *
 * <p>Provides endpoints for creating and retrieving schedules,
 * managing employee-to-shift assignments, retrieving conflicts,
 * and auto-assigning employees to shifts.</p>
 *
 * <h3>Endpoints:</h3>
 * <ul>
 *   <li>POST /schedules - Create a new schedule</li>
 *   <li>GET /schedules/{id} - Get schedule with shifts and assignments</li>
 *   <li>GET /schedules - Get all schedules</li>
 *   <li>POST /schedules/{id}/assign - Assign an employee to a shift</li>
 *   <li>DELETE /schedules/{id}/assign - Remove an assignment</li>
 *   <li>GET /schedules/{id}/conflicts - Get all rule violations</li>
 *   <li>POST /schedules/{id}/auto-assign - Auto-assign employees to shifts</li>
 * </ul>
 */
@Slf4j
@RestController
@RequestMapping("/schedules")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;
    private final AutoAssignService autoAssignService;

    /**
     * Creates a new schedule.
     *
     * @param request the schedule creation request
     * @return 201 Created with the created schedule
     *
     * @apiNote Example request:
     * <pre>
     * POST /schedules
     * {
     *   "name": "Week 15 Schedule",
     *   "startDate": "2026-04-06",
     *   "endDate": "2026-04-12",
     *   "shiftIds": ["shf-06", "shf-07"]
     * }
     * </pre>
     */
    @PostMapping
    public ResponseEntity<ScheduleResponse> createSchedule(
            @Valid @RequestBody CreateScheduleRequest request) {
        log.info("Creating schedule: {} from {} to {}",
                request.getName(),
                request.getStartDate(),
                request.getEndDate());

        Schedule schedule = scheduleService.createSchedule(request);
        ScheduleResponse response = scheduleService.getSchedule(schedule.getId());

        log.info("Created schedule with ID: {}", schedule.getId());

        return ResponseEntity
                .created(URI.create("/schedules/" + schedule.getId()))
                .body(response);
    }

    /**
     * Retrieves a schedule by ID with all shifts and assignments.
     *
     * @param id the schedule ID
     * @return 200 OK with the schedule, or 404 Not Found
     *
     * @apiNote Example: GET /schedules/sch-01
     *
     * <p>Response includes:</p>
     * <ul>
     *   <li>Schedule details (id, name, startDate, endDate)</li>
     *   <li>All shifts in the schedule</li>
     *   <li>All assignments (employee-to-shift mappings)</li>
     * </ul>
     */
    @GetMapping("/{id}")
    public ResponseEntity<ScheduleResponse> getSchedule(@PathVariable String id) {
        log.debug("Getting schedule: {}", id);

        ScheduleResponse response = scheduleService.getSchedule(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves all schedules.
     *
     * @return 200 OK with list of all schedules (without full details)
     *
     * @apiNote Example: GET /schedules
     */
    @GetMapping
    public ResponseEntity<List<ScheduleResponse>> getAllSchedules() {
        log.debug("Getting all schedules");

        List<ScheduleResponse> schedules = scheduleService.getAllSchedules();
        return ResponseEntity.ok(schedules);
    }

    /**
     * Assigns an employee to a shift within a schedule.
     *
     * <p>This endpoint validates the assignment against all business rules:</p>
     * <ul>
     *   <li>RULE-01: No overlapping shifts</li>
     *   <li>RULE-02: Minimum 11 hours rest between shifts</li>
     *   <li>RULE-03: Weekly hours limit</li>
     *   <li>RULE-04: Employee has required skills</li>
     *   <li>RULE-06: Shift is within employee availability</li>
     * </ul>
     *
     * @param id the schedule ID
     * @param request the assignment request containing employeeId and shiftId
     * @return 201 Created with the assignment, or 400 Bad Request if rules violated
     *
     * @apiNote Example request:
     * <pre>
     * POST /schedules/sch-01/assign
     * {
     *   "employeeId": "emp-01",
     *   "shiftId": "shf-01"
     * }
     * </pre>
     */
    @PostMapping("/{id}/assign")
    public ResponseEntity<AssignmentResponse> assignEmployee(
            @PathVariable String id,
            @Valid @RequestBody AssignmentRequest request) {
        log.info("Assigning employee {} to shift {} in schedule {}",
                request.getEmployeeId(),
                request.getShiftId(),
                id);

        Assignment assignment = scheduleService.assignEmployee(
                id,
                request.getEmployeeId(),
                request.getShiftId());

        AssignmentResponse response = AssignmentResponse.fromEntity(assignment);

        log.info("Created assignment: {}", assignment.getId());

        return ResponseEntity
                .created(URI.create("/schedules/" + id + "/assign/" + assignment.getId()))
                .body(response);
    }

    /**
     * Removes an employee-to-shift assignment from a schedule.
     *
     * @param id the schedule ID
     * @param request the assignment request containing employeeId and shiftId
     * @return 204 No Content on success, or 404 Not Found if assignment doesn't exist
     *
     * @apiNote Example request:
     * <pre>
     * DELETE /schedules/sch-01/assign
     * {
     *   "employeeId": "emp-01",
     *   "shiftId": "shf-01"
     * }
     * </pre>
     */
    @DeleteMapping("/{id}/assign")
    public ResponseEntity<Void> removeAssignment(
            @PathVariable String id,
            @Valid @RequestBody AssignmentRequest request) {
        log.info("Removing assignment: employee {} from shift {} in schedule {}",
                request.getEmployeeId(),
                request.getShiftId(),
                id);

        scheduleService.removeAssignment(
                id,
                request.getEmployeeId(),
                request.getShiftId());

        log.info("Removed assignment successfully");

        return ResponseEntity.noContent().build();
    }

    /**
     * Retrieves all rule violations (conflicts) for a schedule.
     *
     * <p>Evaluates all current assignments against business rules and returns
     * a list of violations.</p>
     *
     * @param id the schedule ID
     * @return 200 OK with ConflictResponse containing all violations
     *
     * @apiNote Example: GET /schedules/sch-01/conflicts
     *
     * <p>Response structure:</p>
     * <pre>
     * {
     *   "scheduleId": "sch-01",
     *   "evaluatedAt": "2026-03-30T09:00:00Z",
     *   "totalViolations": 2,
     *   "violations": [
     *     {
     *       "rule": "OVERLAP",
     *       "severity": "ERROR",
     *       "message": "Employee Alice has overlapping shifts...",
     *       "affectedEmployeeId": "emp-01",
     *       "affectedShiftIds": ["shf-01", "shf-03"]
     *     }
     *   ]
     * }
     * </pre>
     */
    @GetMapping("/{id}/conflicts")
    public ResponseEntity<ConflictResponse> getConflicts(@PathVariable String id) {
        log.info("Getting conflicts for schedule: {}", id);

        ConflictResponse response = scheduleService.getConflicts(id);

        log.info("Found {} conflicts for schedule {}", response.getTotalViolations(), id);

        return ResponseEntity.ok(response);
    }

    /**
     * Automatically assigns employees to understaffed shifts.
     *
     * <p>Uses a greedy algorithm to fill shifts:</p>
     * <ol>
     *   <li>Identifies understaffed shifts (required headcount not met)</li>
     *   <li>Prioritizes shifts needing most employees</li>
     *   <li>For each shift, finds eligible employees passing all rules</li>
     *   <li>Assigns employees until headcount is met or no eligible employees remain</li>
     * </ol>
     *
     * @param id the schedule ID
     * @return 200 OK with updated schedule showing new assignments
     *
     * @apiNote Example: POST /schedules/sch-01/auto-assign
     *
     * <p>The algorithm respects all business rules:</p>
     * <ul>
     *   <li>Skill matching</li>
     *   <li>Availability windows</li>
     *   <li>No overlapping shifts</li>
     *   <li>11-hour rest periods</li>
     *   <li>Weekly hour limits</li>
     * </ul>
     */
    @PostMapping("/{id}/auto-assign")
    public ResponseEntity<ScheduleResponse> autoAssign(@PathVariable String id) {
        log.info("Starting auto-assign for schedule: {}", id);

        ScheduleResponse response = autoAssignService.autoAssign(id);

        log.info("Auto-assign completed for schedule: {}", id);

        return ResponseEntity.ok(response);
    }
}

