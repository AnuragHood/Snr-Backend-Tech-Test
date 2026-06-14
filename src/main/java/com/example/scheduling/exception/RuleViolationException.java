package com.example.scheduling.exception;

import com.example.scheduling.rules.Violation;
import lombok.Getter;

import java.util.List;

/**
 * Exception thrown when an assignment violates business rules.
 */
@Getter
public class RuleViolationException extends RuntimeException {

    private final List<Violation> violations;

    public RuleViolationException(List<Violation> violations) {
        super(buildMessage(violations));
        this.violations = violations;
    }

    public RuleViolationException(String message, List<Violation> violations) {
        super(message);
        this.violations = violations;
    }

    private static String buildMessage(List<Violation> violations) {
        if (violations == null || violations.isEmpty()) {
            return "Business rule violation";
        }
        return String.format("Assignment violates %d business rule(s): %s",
            violations.size(),
            violations.stream()
                .map(Violation::getRule)
                .distinct()
                .reduce((a, b) -> a + ", " + b)
                .orElse(""));
    }

    /**
     * Returns the count of ERROR-level violations.
     */
    public long getErrorCount() {
        return violations.stream()
            .filter(Violation::isError)
            .count();
    }

    /**
     * Returns the count of WARNING-level violations.
     */
    public long getWarningCount() {
        return violations.stream()
            .filter(Violation::isWarning)
            .count();
    }
}

