package com.example.scheduling.exception;

/**
 * Exception thrown when a shift is not found.
 */
public class ShiftNotFoundException extends RuntimeException {

    public ShiftNotFoundException(String id) {
        super("Shift not found with id: " + id);
    }

    public ShiftNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}

