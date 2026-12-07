package org.acme.openapi.cli.formatters;

import java.util.List;
import org.acme.openapi.violations.Violation;

/** Interface for formatting validation violations in different output formats. */
public interface ViolationFormatter {

    /**
     * Format violations for output.
     *
     * @param violations List of violations to format
     * @param specFileName Name of the spec file being validated
     * @return Formatted string output
     */
    String format(List<Violation> violations, String specFileName);
}
