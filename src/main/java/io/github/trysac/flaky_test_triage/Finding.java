package io.github.trysac.flaky_test_triage;

/**
 * One diagnosed cause of flakiness.
 *
 * @param rule rule id, for example {@code SK091-R01}
 * @param file path of the source file, with {@code /} separators
 * @param line 1-based line number
 * @param method enclosing test method, or an empty string at class level
 * @param message the cause
 * @param fix the minimal fix
 */
public record Finding(
    String rule, String file, int line, String method, String message, String fix) {}
