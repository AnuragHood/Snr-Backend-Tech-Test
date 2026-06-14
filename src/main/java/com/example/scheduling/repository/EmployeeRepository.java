package com.example.scheduling.repository;

import org.springframework.stereotype.Repository;

import com.example.scheduling.domain.Employee;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Thread-safe in-memory repository for Employee entities.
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
public class EmployeeRepository {

    private final ConcurrentHashMap<String, Employee> storage = new ConcurrentHashMap<>();

    // Secondary index for email lookups
    private final ConcurrentHashMap<String, String> emailIndex = new ConcurrentHashMap<>();

    /**
     * Saves an employee to the repository.
     *
     * <p>If an employee with the same ID already exists, it will be replaced.
     * The email index is also updated accordingly.</p>
     *
     * @param employee the employee to save (must not be null)
     * @return the saved employee
     * @throws IllegalArgumentException if employee is null
     */
    public Employee save(Employee employee) {
        Objects.requireNonNull(employee, "employee must not be null");

        log.trace("Saving employee: id={}, name={}", employee.getId(), employee.getName());

        // Remove old email index if updating
        Employee existing = storage.get(employee.getId());
        if (existing != null && !existing.getEmail().equals(employee.getEmail())) {
            emailIndex.remove(existing.getEmail());
        }

        storage.put(employee.getId(), employee);
        emailIndex.put(employee.getEmail(), employee.getId());

        log.trace("Employee saved successfully: id={}", employee.getId());
        return employee;
    }

    /**
     * Finds an employee by their unique ID.
     *
     * @param id the employee ID
     * @return an Optional containing the employee, or empty if not found
     */
    public Optional<Employee> findById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }

        log.trace("Finding employee by id: {}", id);
        return Optional.ofNullable(storage.get(id));
    }

    /**
     * Finds an employee by their email address.
     *
     * @param email the employee's email
     * @return an Optional containing the employee, or empty if not found
     */
    public Optional<Employee> findByEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }

        log.trace("Finding employee by email: {}", email);
        String employeeId = emailIndex.get(email.toLowerCase().trim());
        if (employeeId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(storage.get(employeeId));
    }

    /**
     * Returns all employees in the repository.
     *
     * <p>The returned list is a defensive copy and can be safely modified
     * without affecting the repository's internal state.</p>
     *
     * @return a list of all employees (never null)
     */
    public List<Employee> findAll() {
        log.trace("Finding all employees, count: {}", storage.size());
        return new ArrayList<>(storage.values());
    }

    /**
     * Deletes an employee by their ID.
     *
     * <p>If no employee exists with the given ID, this method does nothing.</p>
     *
     * @param id the employee ID to delete
     */
    public void deleteById(String id) {
        if (id == null || id.isBlank()) {
            return;
        }

        log.trace("Deleting employee by id: {}", id);
        Employee removed = storage.remove(id);
        if (removed != null) {
            emailIndex.remove(removed.getEmail());
            log.trace("Employee deleted: id={}", id);
        }
    }

    /**
     * Checks if an employee exists with the given ID.
     *
     * @param id the employee ID
     * @return true if an employee exists with this ID
     */
    public boolean existsById(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        return storage.containsKey(id);
    }

    /**
     * Checks if an employee exists with the given email.
     *
     * @param email the email to check
     * @return true if an employee exists with this email
     */
    public boolean existsByEmail(String email) {
        if (email == null || email.isBlank()) {
            return false;
        }
        return emailIndex.containsKey(email.toLowerCase().trim());
    }

    /**
     * Returns the count of employees in the repository.
     *
     * @return the number of employees
     */
    public long count() {
        return storage.size();
    }

    /**
     * Removes all employees from the repository.
     *
     * <p><b>Warning:</b> This operation cannot be undone.</p>
     */
    public void clear() {
        log.trace("Clearing all employees");
        storage.clear();
        emailIndex.clear();
    }

    /**
     * Finds all employees that have all the specified skills.
     *
     * @param requiredSkills the skills that employees must have
     * @return a list of employees with all required skills
     */
    public List<Employee> findBySkillsContainingAll(List<String> requiredSkills) {
        if (requiredSkills == null || requiredSkills.isEmpty()) {
            return findAll();
        }

        log.trace("Finding employees with skills: {}", requiredSkills);
        return storage.values().stream()
            .filter(emp -> emp.hasAllSkills(requiredSkills))
            .collect(Collectors.toCollection(ArrayList::new));
    }
}

