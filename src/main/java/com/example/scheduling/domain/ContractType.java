package com.example.scheduling.domain;

/**
 * Represents the contract type of an employee.
 *
 * <p>This enum defines whether an employee works full-time or part-time,
 * which affects their maximum weekly hours and scheduling constraints.</p>
 */
public enum ContractType {

    /**
     * Full-time employment, typically 40 hours per week.
     */
    FULL_TIME,

    /**
     * Part-time employment, typically 20 hours per week or less.
     */
    PART_TIME
}

