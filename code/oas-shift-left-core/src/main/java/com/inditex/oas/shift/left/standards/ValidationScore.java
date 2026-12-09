package com.inditex.oas.shift.left.standards;

import com.inditex.oas.shift.left.violations.Violation;
import java.util.List;
import java.util.Objects;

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

    /** Letter grade scale from the Inditex API Scoring system (ordered lowest to highest). */
    public enum Grade {
        /** Poor ({@code < 50}). */
        D("D", "Poor"),
        /** Needs Improvement ({@code 50–74.99}). */
        C("C", "Needs Improvement"),
        /** Good ({@code 75–89.99}). */
        B("B", "Good"),
        /** Very Good ({@code 90–99.99}). */
        A("A", "Very Good"),
        /** Excellent ({@code 100}). */
        A_PLUS("A+", "Excellent");

        private final String label;
        private final String description;

        Grade(String label, String description) {
            this.label = label;
            this.description = description;
        }

        /** Returns the display label (e.g., {@code "A+"}, {@code "A"}, {@code "D"}). */
        public String label() {
            return label;
        }

        /** Returns the human-readable quality description (e.g., {@code "Excellent"}). */
        public String description() {
            return description;
        }

        /**
         * Returns {@code true} if this grade is greater than or equal to {@code minimum}.
         *
         * @param minimum minimum required grade
         * @return {@code true} when this grade meets or exceeds {@code minimum}
         */
        public boolean isAtLeast(Grade minimum) {
            Objects.requireNonNull(minimum, "minimum grade cannot be null");
            return this.ordinal() >= minimum.ordinal();
        }

        /**
         * Maps a numeric score in {@code [0.0, 100.0]} to its corresponding {@link Grade}.
         *
         * @param score numeric score
         * @return matching grade
         */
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
