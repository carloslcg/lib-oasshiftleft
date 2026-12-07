package org.acme.openapi.standards;

import java.util.List;
import java.util.Objects;
import org.acme.openapi.violations.Violation;

/**
 * Inditex-style API scoring result (0–100 score and {@link Grade} from {@code A+} to {@code D}).
 *
 * @param score numeric score in {@code [0.0, 100.0]}
 * @param grade letter grade ({@code A+}, {@code A}, {@code B}, {@code C}, or {@code D})
 * @param errors count of {@code MUST} / {@code MUST NOT} violations
 * @param warnings count of {@code SHOULD} / {@code SHOULD NOT} violations
 * @param totalRules total number of evaluated validation rules
 * @param violations all non-excepted violations
 */
public record ValidationScore(
        double score,
        Grade grade,
        int errors,
        int warnings,
        int totalRules,
        List<Violation> violations) {

    /** Default error penalty multiplier used by the Inditex API Scoring service. */
    public static final double DEFAULT_ERROR_WEIGHT = 5.0;

    public ValidationScore {
        Objects.requireNonNull(grade, "grade cannot be null");
        violations = violations != null ? List.copyOf(violations) : List.of();
    }

    /** Letter grade scale from the Inditex API Scoring system. */
    public enum Grade {
        A_PLUS("A+", "Excellent"),
        A("A", "Very Good"),
        B("B", "Good"),
        C("C", "Needs Improvement"),
        D("D", "Poor");

        private final String label;
        private final String description;

        Grade(String label, String description) {
            this.label = label;
            this.description = description;
        }

        public String label() {
            return label;
        }

        public String description() {
            return description;
        }

        public static Grade fromScore(double score) {
            if (score >= 100.0) {
                return A_PLUS;
            }
            if (score >= 90.0) {
                return A;
            }
            if (score >= 75.0) {
                return B;
            }
            if (score >= 50.0) {
                return C;
            }
            return D;
        }
    }

    /** Calculates a {@link ValidationScore} using {@link #DEFAULT_ERROR_WEIGHT}. */
    public static ValidationScore calculate(
            int errors, int warnings, int totalRules, List<Violation> violations) {
        return calculate(errors, warnings, totalRules, DEFAULT_ERROR_WEIGHT, violations);
    }

    /** Calculates a {@link ValidationScore} with a custom error weight multiplier. */
    public static ValidationScore calculate(
            int errors,
            int warnings,
            int totalRules,
            double errorWeight,
            List<Violation> violations) {
        if (totalRules <= 0 || (errors == 0 && warnings == 0)) {
            return new ValidationScore(
                    100.0, Grade.A_PLUS, errors, warnings, Math.max(totalRules, 0), violations);
        }
        var weightedBreaches = (errors * errorWeight) + warnings;
        var deduction = (weightedBreaches / totalRules) * 10.0;
        var rawScore = Math.max(0.0, Math.min(100.0, 100.0 - deduction));
        var roundedScore = Math.round(rawScore * 100.0) / 100.0;
        return new ValidationScore(
                roundedScore,
                Grade.fromScore(roundedScore),
                errors,
                warnings,
                totalRules,
                violations);
    }
}
