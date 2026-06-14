package com.example.scheduling.controller;

import com.example.scheduling.domain.Shift;
import com.example.scheduling.dto.request.CreateShiftRequest;
import com.example.scheduling.dto.response.ShiftResponse;
import com.example.scheduling.service.ShiftService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/**
 * REST controller for managing shifts.
 *
 * <p>Provides endpoints for creating and retrieving shifts.</p>
 *
 * <h3>Endpoints:</h3>
 * <ul>
 *   <li>POST /shifts - Create a new shift</li>
 *   <li>GET /shifts/{id} - Get shift by ID</li>
 *   <li>GET /shifts - Get all shifts (optionally filtered by schedule)</li>
 * </ul>
 */
@Slf4j
@RestController
@RequestMapping("/shifts")
@RequiredArgsConstructor
public class ShiftController {

    private final ShiftService shiftService;

    /**
     * Creates a new shift.
     *
     * @param request the shift creation request
     * @return 201 Created with the created shift
     *
     * @apiNote Example request:
     * <pre>
     * POST /shifts
     * {
     *   "startDatetime": "2026-03-30T06:00:00",
     *   "endDatetime": "2026-03-30T14:00:00",
     *   "location": "Warehouse A",
     *   "requiredHeadcount": 2,
     *   "requiredSkills": ["FORKLIFT_CERTIFIED"]
     * }
     * </pre>
     */
    @PostMapping
    public ResponseEntity<ShiftResponse> createShift(
            @Valid @RequestBody CreateShiftRequest request) {
        log.info("Creating shift at {} from {} to {}",
                request.getLocation(),
                request.getStartDatetime(),
                request.getEndDatetime());

        Shift shift = shiftService.createShift(request);
        ShiftResponse response = ShiftResponse.fromEntity(shift);

        log.info("Created shift with ID: {}", shift.getId());

        return ResponseEntity
                .created(URI.create("/shifts/" + shift.getId()))
                .body(response);
    }

    /**
     * Retrieves a shift by ID.
     *
     * @param id the shift ID
     * @return 200 OK with the shift, or 404 Not Found
     *
     * @apiNote Example: GET /shifts/shf-01
     */
    @GetMapping("/{id}")
    public ResponseEntity<ShiftResponse> getShift(@PathVariable String id) {
        log.debug("Getting shift: {}", id);

        Shift shift = shiftService.getShift(id);
        return ResponseEntity.ok(ShiftResponse.fromEntity(shift));
    }

    /**
     * Retrieves shifts, optionally filtered by schedule ID.
     *
     * @param scheduleId optional schedule ID to filter shifts
     * @return 200 OK with list of shifts
     *
     * @apiNote Examples:
     * <ul>
     *   <li>GET /shifts - returns all shifts</li>
     *   <li>GET /shifts?scheduleId=sch-01 - returns shifts for schedule sch-01</li>
     * </ul>
     */
    @GetMapping
    public ResponseEntity<List<ShiftResponse>> getShifts(
            @RequestParam(required = false) String scheduleId) {
        log.debug("Getting shifts, scheduleId filter: {}", scheduleId);

        List<Shift> shifts;
        if (scheduleId != null && !scheduleId.isBlank()) {
            shifts = shiftService.getShiftsByScheduleId(scheduleId);
        } else {
            shifts = shiftService.getAllShifts();
        }

        List<ShiftResponse> response = shifts.stream()
                .map(ShiftResponse::fromEntity)
                .toList();

        return ResponseEntity.ok(response);
    }
}

