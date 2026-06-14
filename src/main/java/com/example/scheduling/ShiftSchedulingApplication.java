package com.example.scheduling;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main application class for the Shift Scheduling API.
 *
 * <p>This application provides a REST API for managing employee shift schedules,
 * including workforce scheduling constraints such as skill matching, availability,
 * rest periods, and weekly hour limits.</p>
 *
 * @author Technical Assessment Candidate
 * @version 1.0.0
 */
@SpringBootApplication
public class ShiftSchedulingApplication {

    public static void main(String[] args) {
        SpringApplication.run(ShiftSchedulingApplication.class, args);
    }

}

