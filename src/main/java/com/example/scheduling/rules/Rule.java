package com.example.scheduling.rules;

import java.util.List;

/**
 * Contract for implementing business rules that validate shift assignments.
 *
 * <p>Each implementation of this interface represents a single business rule
 * that can validate an assignment and return any violations found.</p>
 *
 * <h3>Contract:</h3>
 * <ul>
 *   <li>Implementations must be stateless and thread-safe</li>
 *   <li>The {@link #evaluate(RuleContext)} method must never return null</li>
 *   <li>If no violations are found, return an empty list</li>
 *   <li>Each violation should have complete information for error reporting</li>
 * </ul>
 *
 * <h3>Implementation Guidelines:</h3>
 * <ol>
 *   <li>Use the {@code @Component} annotation so Spring can discover the rule</li>
 *   <li>Keep each rule focused on a single concern</li>
 *   <li>Use the {@link Violation} factory methods for consistency</li>
 *   <li>Add logging at DEBUG level for troubleshooting</li>
 * </ol>
 *
 * <h3>Example Implementation:</h3>
 * <pre>{@code
 * @Component
 * public class SkillMatchRule implements Rule {
 *     @Override
 *     public List<Violation> evaluate(RuleContext context) {
 *         // Check if employee has required skills
 *         if (!context.getEmployee().hasAllSkills(context.getShift().getRequiredSkills())) {
 *             return List.of(Violation.skillMismatch(...));
 *         }
 *         return Collections.emptyList();
 *     }
 *
 *     @Override
 *     public String getRuleName() {
 *         return "SKILL_MATCH";
 *     }
 * }
 * }</pre>
 *
 * @see RuleContext
 * @see Violation
 * @see RuleEngine
 */
public interface Rule {

    /**
     * Evaluates the rule against the given context and returns any violations found.
     *
     * <p>This method should examine the assignment in the context and check if it
     * violates the business rule. If violations are found, they should be returned
     * as a list; otherwise, an empty list should be returned.</p>
     *
     * @param context the context containing the assignment and related data
     * @return a list of violations (never null, may be empty)
     */
    List<Violation> evaluate(RuleContext context);

    /**
     * Returns the name of this rule for logging and identification purposes.
     *
     * <p>This should match the rule constant in {@link Violation} (e.g., "OVERLAP").</p>
     *
     * @return the rule name
     */
    String getRuleName();

    /**
     * Returns the priority of this rule for execution ordering.
     *
     * <p>Rules with lower priority values are executed first.
     * The default priority is 100.</p>
     *
     * @return the rule priority
     */
    default int getPriority() {
        return 100;
    }

    /**
     * Indicates whether this rule should stop evaluation if a violation is found.
     *
     * <p>If true, the rule engine will not evaluate subsequent rules after
     * this rule finds a violation. Default is false (continue evaluation).</p>
     *
     * @return true if evaluation should stop on violation
     */
    default boolean isTerminating() {
        return false;
    }
}

