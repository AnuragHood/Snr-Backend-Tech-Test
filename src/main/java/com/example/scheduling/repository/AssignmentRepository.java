package com.example.scheduling.repository;

import org.springframework.stereotype.Repository;

import com.example.scheduling.domain.Assignment;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Thread-safe in-memory repository for Assignment entities.
 *
 * <p>This repository uses a {@link ConcurrentHashMap} for storage, providing
 * thread-safe read and write operations without external synchronization.</p>
 *
 * <p>Additionally maintains secondary indexes for efficient lookups by
 * scheduleId, employeeId, and shiftId.</p>
 *
 * <p>All collection-returning methods return defensive copies to prevent
 * external modification of the internal state.</p>
 *
 * <p><b>Thread Safety:</b> All public methods are thread-safe. However, compound
 * operations (check-then-act) should be synchronized externally if atomicity
 * is required.</p>
 */
@Slf4j
@Repository
public class AssignmentRepository {

    // Primary storage by ID
    private final ConcurrentHashMap<String, Assignment> storage = new ConcurrentHashMap<>();

    // Secondary index by composite key (employeeId:shiftId:scheduleId)
    private final ConcurrentHashMap<String, String> compositeKeyIndex = new ConcurrentHashMap<>();

    /**
     * Saves an assignment to the repository.
     *
     * <p>If an assignment with the same ID already exists, it will be replaced.
     * The composite key index is also updated accordingly.</p>
     *
     * @param assignment the assignment to save (must not be null)
     * @return the saved assignment
     * @throws IllegalArgumentException if assignment is null
     */
    public Assignment save(Assignment assignment) {
        Objects.requireNonNull(assignment, "assignment must not be null");

        log.trace("Saving assignment: id={}, employeeId={}, shiftId={}, scheduleId={}",
            assignment.getId(), assignment.getEmployeeId(),
            assignment.getShiftId(), assignment.getScheduleId());

        storage.put(assignment.getId(), assignment);
        compositeKeyIndex.put(assignment.getCompositeKey(), assignment.getId());

        log.trace("Assignment saved successfully: id={}", assignment.getId());
        return assignment;
    }

    /**
     * Finds an assignment by its unique ID.
     *
     * @param id the assignment ID
     * @return an Optional containing the assignment, or empty if not found
     */
    public Optional<Assignment> findById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }

        log.trace("Finding assignment by id: {}", id);
        return Optional.ofNullable(storage.get(id));
    }

    /**
     * Returns all assignments in the repository.
     *
     * <p>The returned list is a defensive copy and can be safely modified
     * without affecting the repository's internal state.</p>
     *
     * @return a list of all assignments (never null)
     */
    public List<Assignment> findAll() {
        log.trace("Finding all assignments, count: {}", storage.size());
        return new ArrayList<>(storage.values());
    }

    /**
     * Deletes an assignment by its ID.
     *
     * <p>If no assignment exists with the given ID, this method does nothing.</p>
     *
     * @param id the assignment ID to delete
     */
    public void deleteById(String id) {
        if (id == null || id.isBlank()) {
            return;
        }

        log.trace("Deleting assignment by id: {}", id);
        Assignment removed = storage.remove(id);
        if (removed != null) {
            compositeKeyIndex.remove(removed.getCompositeKey());
            log.trace("Assignment deleted: id={}", id);
        }
    }

    /**
     * Checks if an assignment exists with the given ID.
     *
     * @param id the assignment ID
     * @return true if an assignment exists with this ID
     */
    public boolean existsById(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        return storage.containsKey(id);
    }

    /**
     * Finds all assignments for a specific schedule.
     *
     * @param scheduleId the schedule ID
     * @return a list of assignments for the schedule
     */
    public List<Assignment> findByScheduleId(String scheduleId) {
        if (scheduleId == null || scheduleId.isBlank()) {
            return new ArrayList<>();
        }

        log.trace("Finding assignments by scheduleId: {}", scheduleId);
        return storage.values().stream()
            .filter(a -> a.getScheduleId().equals(scheduleId))
            .collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * Finds all assignments for a specific employee.
     *
     * @param employeeId the employee ID
     * @return a list of assignments for the employee
     */
    public List<Assignment> findByEmployeeId(String employeeId) {
        if (employeeId == null || employeeId.isBlank()) {
            return new ArrayList<>();
        }

        log.trace("Finding assignments by employeeId: {}", employeeId);
        return storage.values().stream()
            .filter(a -> a.getEmployeeId().equals(employeeId))
            .collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * Finds all assignments for a specific shift.
     *
     * @param shiftId the shift ID
     * @return a list of assignments for the shift
     */
    public List<Assignment> findByShiftId(String shiftId) {
        if (shiftId == null || shiftId.isBlank()) {
            return new ArrayList<>();
        }

        log.trace("Finding assignments by shiftId: {}", shiftId);
        return storage.values().stream()
            .filter(a -> a.getShiftId().equals(shiftId))
            .collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * Finds an assignment by its composite key (scheduleId + employeeId + shiftId).
     *
     * @param scheduleId the schedule ID
     * @param employeeId the employee ID
     * @param shiftId the shift ID
     * @return an Optional containing the assignment, or empty if not found
     */
    public Optional<Assignment> findByScheduleIdAndEmployeeIdAndShiftId(
            String scheduleId, String employeeId, String shiftId) {

        if (scheduleId == null || employeeId == null || shiftId == null) {
            return Optional.empty();
        }

        String compositeKey = Assignment.compositeKey(employeeId, shiftId, scheduleId);
        String assignmentId = compositeKeyIndex.get(compositeKey);

        log.trace("Finding assignment by composite key: {}", compositeKey);

        if (assignmentId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(storage.get(assignmentId));
    }

    /**
     * Deletes an assignment by its composite key (scheduleId + employeeId + shiftId).
     *
     * @param scheduleId the schedule ID
     * @param employeeId the employee ID
     * @param shiftId the shift ID
     */
    public void deleteByScheduleIdAndEmployeeIdAndShiftId(
            String scheduleId, String employeeId, String shiftId) {

        if (scheduleId == null || employeeId == null || shiftId == null) {
            return;
        }

        String compositeKey = Assignment.compositeKey(employeeId, shiftId, scheduleId);
        String assignmentId = compositeKeyIndex.remove(compositeKey);

        log.trace("Deleting assignment by composite key: {}", compositeKey);

        if (assignmentId != null) {
            storage.remove(assignmentId);
            log.trace("Assignment deleted by composite key: {}", compositeKey);
        }
    }

    /**
     * Finds all assignments for a specific employee within a specific schedule.
     *
     * @param employeeId the employee ID
     * @param scheduleId the schedule ID
     * @return a list of assignments for the employee in the schedule
     */
    public List<Assignment> findByEmployeeIdAndScheduleId(String employeeId, String scheduleId) {
        if (employeeId == null || scheduleId == null) {
            return new ArrayList<>();
        }

        log.trace("Finding assignments by employeeId={} and scheduleId={}", employeeId, scheduleId);
        return storage.values().stream()
            .filter(a -> a.getEmployeeId().equals(employeeId) && a.getScheduleId().equals(scheduleId))
            .collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * Checks if an assignment exists with the given composite key.
     *
     * @param scheduleId the schedule ID
     * @param employeeId the employee ID
     * @param shiftId the shift ID
     * @return true if such an assignment exists
     */
    public boolean existsByScheduleIdAndEmployeeIdAndShiftId(
            String scheduleId, String employeeId, String shiftId) {

        if (scheduleId == null || employeeId == null || shiftId == null) {
            return false;
        }

        String compositeKey = Assignment.compositeKey(employeeId, shiftId, scheduleId);
        return compositeKeyIndex.containsKey(compositeKey);
    }

    /**
     * Returns the count of assignments in the repository.
     *
     * @return the number of assignments
     */
    public long count() {
        return storage.size();
    }

    /**
     * Counts assignments for a specific shift.
     *
     * @param shiftId the shift ID
     * @return the number of assignments for the shift
     */
    public long countByShiftId(String shiftId) {
        if (shiftId == null || shiftId.isBlank()) {
            return 0;
        }
        return storage.values().stream()
            .filter(a -> a.getShiftId().equals(shiftId))
            .count();
    }

    /**
     * Removes all assignments from the repository.
     *
     * <p><b>Warning:</b> This operation cannot be undone.</p>
     */
    public void clear() {
        log.trace("Clearing all assignments");
        storage.clear();
        compositeKeyIndex.clear();
    }

    /**
     * Deletes all assignments for a specific schedule.
     *
     * @param scheduleId the schedule ID
     */
    public void deleteByScheduleId(String scheduleId) {
        if (scheduleId == null || scheduleId.isBlank()) {
            return;
        }

        log.trace("Deleting all assignments for scheduleId: {}", scheduleId);

        List<Assignment> toDelete = findByScheduleId(scheduleId);
        for (Assignment assignment : toDelete) {
            storage.remove(assignment.getId());
            compositeKeyIndex.remove(assignment.getCompositeKey());
        }

        log.trace("Deleted {} assignments for scheduleId: {}", toDelete.size(), scheduleId);
    }
}

