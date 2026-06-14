package com.example.scheduling.exception;

/**
 * Exception thrown when an assignment is not found.
 */
public class AssignmentNotFoundException extends RuntimeException {

    public AssignmentNotFoundException(String scheduleId, String employeeId, String shiftId) {
        super(String.format("Assignment not found for schedule=%s, employee=%s, shift=%s",
            scheduleId, employeeId, shiftId));
    }

    public AssignmentNotFoundException(String message) {
        super(message);
    }
}

