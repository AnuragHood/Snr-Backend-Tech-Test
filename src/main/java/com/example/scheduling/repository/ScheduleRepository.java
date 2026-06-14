package com.example.scheduling.repository;

import org.springframework.stereotype.Repository;

import com.example.scheduling.domain.Schedule;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Thread-safe in-memory repository for Schedule entities.
 *
 * <p>This repository uses a {@link ConcurrentHashMap} for storage, providing
 * thread-safe read and write operations without external synchronization.</p>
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
public class ScheduleRepository {

    private final ConcurrentHashMap<String, Schedule> storage = new ConcurrentHashMap<>();

    /**
     * Saves a schedule to the repository.
     *
     * <p>If a schedule with the same ID already exists, it will be replaced.</p>
     *
     * @param schedule the schedule to save (must not be null)
     * @return the saved schedule
     * @throws IllegalArgumentException if schedule is null
     */
    public Schedule save(Schedule schedule) {
        Objects.requireNonNull(schedule, "schedule must not be null");

        log.trace("Saving schedule: id={}, name={}", schedule.getId(), schedule.getName());

        storage.put(schedule.getId(), schedule);

        log.trace("Schedule saved successfully: id={}", schedule.getId());
        return schedule;
    }

    /**
     * Finds a schedule by its unique ID.
     *
     * @param id the schedule ID
     * @return an Optional containing the schedule, or empty if not found
     */
    public Optional<Schedule> findById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }

        log.trace("Finding schedule by id: {}", id);
        return Optional.ofNullable(storage.get(id));
    }

    /**
     * Returns all schedules in the repository.
     *
     * <p>The returned list is a defensive copy and can be safely modified
     * without affecting the repository's internal state.</p>
     *
     * @return a list of all schedules (never null)
     */
    public List<Schedule> findAll() {
        log.trace("Finding all schedules, count: {}", storage.size());
        return new ArrayList<>(storage.values());
    }

    /**
     * Deletes a schedule by its ID.
     *
     * <p>If no schedule exists with the given ID, this method does nothing.</p>
     *
     * @param id the schedule ID to delete
     */
    public void deleteById(String id) {
        if (id == null || id.isBlank()) {
            return;
        }

        log.trace("Deleting schedule by id: {}", id);
        Schedule removed = storage.remove(id);
        if (removed != null) {
            log.trace("Schedule deleted: id={}", id);
        }
    }

    /**
     * Checks if a schedule exists with the given ID.
     *
     * @param id the schedule ID
     * @return true if a schedule exists with this ID
     */
    public boolean existsById(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        return storage.containsKey(id);
    }

    /**
     * Returns the count of schedules in the repository.
     *
     * @return the number of schedules
     */
    public long count() {
        return storage.size();
    }

    /**
     * Removes all schedules from the repository.
     *
     * <p><b>Warning:</b> This operation cannot be undone.</p>
     */
    public void clear() {
        log.trace("Clearing all schedules");
        storage.clear();
    }

    /**
     * Finds all schedules that contain a specific date.
     *
     * @param date the date to check
     * @return a list of schedules containing the date
     */
    public List<Schedule> findByDateContaining(LocalDate date) {
        if (date == null) {
            return new ArrayList<>();
        }

        log.trace("Finding schedules containing date: {}", date);
        return storage.values().stream()
            .filter(schedule -> schedule.containsDate(date))
            .collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * Finds all schedules that contain a specific shift.
     *
     * @param shiftId the shift ID to search for
     * @return a list of schedules containing the shift
     */
    public List<Schedule> findByShiftId(String shiftId) {
        if (shiftId == null || shiftId.isBlank()) {
            return new ArrayList<>();
        }

        log.trace("Finding schedules containing shift: {}", shiftId);
        return storage.values().stream()
            .filter(schedule -> schedule.containsShift(shiftId))
            .collect(Collectors.toCollection(ArrayList::new));
    }
}

