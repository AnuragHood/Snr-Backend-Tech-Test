package com.example.scheduling.exception;

/**
 * Exception thrown when a duplicate entity is detected.
 */
public class DuplicateEntityException extends RuntimeException {

    public DuplicateEntityException(String message) {
        super(message);
    }

    public static DuplicateEntityException duplicateEmail(String email) {
        return new DuplicateEntityException("Employee with email already exists: " + email);
    }

    public static DuplicateEntityException duplicateAssignment(String employeeId, String shiftId) {
        return new DuplicateEntityException(
            String.format("Employee %s is already assigned to shift %s", employeeId, shiftId));
    }
}

