package com.example.scheduling.repository;

import org.springframework.stereotype.Repository;

import com.example.scheduling.domain.Shift;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Thread-safe in-memory repository for Shift entities.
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
public class ShiftRepository {

    private final ConcurrentHashMap<String, Shift> storage = new ConcurrentHashMap<>();

    /**
     * Saves a shift to the repository.
     *
     * <p>If a shift with the same ID already exists, it will be replaced.</p>
     *
     * @param shift the shift to save (must not be null)
     * @return the saved shift
     * @throws IllegalArgumentException if shift is null
     */
    public Shift save(Shift shift) {
        Objects.requireNonNull(shift, "shift must not be null");

        log.trace("Saving shift: id={}, start={}, end={}",
            shift.getId(), shift.getStartDatetime(), shift.getEndDatetime());

        storage.put(shift.getId(), shift);

        log.trace("Shift saved successfully: id={}", shift.getId());
        return shift;
    }

    /**
     * Finds a shift by its unique ID.
     *
     * @param id the shift ID
     * @return an Optional containing the shift, or empty if not found
     */
    public Optional<Shift> findById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }

        log.trace("Finding shift by id: {}", id);
        return Optional.ofNullable(storage.get(id));
    }

    /**
     * Returns all shifts in the repository.
     *
     * <p>The returned list is a defensive copy and can be safely modified
     * without affecting the repository's internal state.</p>
     *
     * @return a list of all shifts (never null)
     */
    public List<Shift> findAll() {
        log.trace("Finding all shifts, count: {}", storage.size());
        return new ArrayList<>(storage.values());
    }

    /**
     * Finds all shifts with IDs in the given list.
     *
     * <p>This method is useful for loading all shifts belonging to a schedule.</p>
     *
     * @param ids the list of shift IDs to find
     * @return a list of found shifts (may be smaller than input if some IDs don't exist)
     */
    public List<Shift> findAllByIdIn(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return new ArrayList<>();
        }

        log.trace("Finding shifts by ids: {}", ids);
        return ids.stream()
            .map(storage::get)
            .filter(Objects::nonNull)
            .collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * Deletes a shift by its ID.
     *
     * <p>If no shift exists with the given ID, this method does nothing.</p>
     *
     * @param id the shift ID to delete
     */
    public void deleteById(String id) {
        if (id == null || id.isBlank()) {
            return;
        }

        log.trace("Deleting shift by id: {}", id);
        Shift removed = storage.remove(id);
        if (removed != null) {
            log.trace("Shift deleted: id={}", id);
        }
    }

    /**
     * Checks if a shift exists with the given ID.
     *
     * @param id the shift ID
     * @return true if a shift exists with this ID
     */
    public boolean existsById(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        return storage.containsKey(id);
    }

    /**
     * Returns the count of shifts in the repository.
     *
     * @return the number of shifts
     */
    public long count() {
        return storage.size();
    }

    /**
     * Removes all shifts from the repository.
     *
     * <p><b>Warning:</b> This operation cannot be undone.</p>
     */
    public void clear() {
        log.trace("Clearing all shifts");
        storage.clear();
    }

    /**
     * Finds all shifts that start on a given date.
     *
     * @param date the date to search for
     * @return a list of shifts starting on that date
     */
    public List<Shift> findByStartDate(LocalDate date) {
        if (date == null) {
            return new ArrayList<>();
        }

        log.trace("Finding shifts by start date: {}", date);
        return storage.values().stream()
            .filter(shift -> shift.getStartDatetime().toLocalDate().equals(date))
            .collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * Finds all shifts within a date range (inclusive).
     *
     * @param startDate the start of the date range
     * @param endDate the end of the date range
     * @return a list of shifts within the range
     */
    public List<Shift> findByDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            return new ArrayList<>();
        }

        log.trace("Finding shifts between {} and {}", startDate, endDate);
        return storage.values().stream()
            .filter(shift -> {
                LocalDate shiftDate = shift.getStartDatetime().toLocalDate();
                return !shiftDate.isBefore(startDate) && !shiftDate.isAfter(endDate);
            })
            .collect(Collectors.toCollection(ArrayList::new));
    }
}

