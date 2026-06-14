package com.example.scheduling.exception;

/**
 * Exception thrown when a schedule is not found.
 */
public class ScheduleNotFoundException extends RuntimeException {

    public ScheduleNotFoundException(String id) {
        super("Schedule not found with id: " + id);
    }

    public ScheduleNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}

