package io.github.trysac.flaky_test_triage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests of the JSON and Markdown renderers and of the error type. */
class ReporterTest {
  private static final String Q = Character.toString(34);
  private static final String BS = Character.toString(92);
  private static final String LF = Character.toString(10);

  @Test
  void jsonEscapesSpecialCharacters() {
    String message =
        "a"
            + Q
            + "b"
            + BS
            + "c"
            + LF
            + Character.toString(13)
            + Character.toString(9)
            + Character.toString(1);
    String json =
        Reporter.json(List.of(new Finding("SK091-R01", "ATest.java", 3, "", message, "fix")));
    String expected =
        Q
            + "message"
            + Q
            + ": "
            + Q
            + "a"
            + BS
            + Q
            + "b"
            + BS
            + BS
            + "c"
            + BS
            + "n"
            + BS
            + "r"
            + BS
            + "t"
            + BS
            + "u0001"
            + Q;
    assertTrue(json.contains(expected), json);
    assertTrue(json.contains(Q + "method" + Q + ": null"));
  }

  @Test
  void emptyReports() {
    assertTrue(Reporter.json(List.of()).contains(Q + "findings" + Q + ": []"));
    assertEquals(
        "# Flaky test triage" + LF + LF + "Findings: 0" + LF + LF + "No findings." + LF,
        Reporter.markdown(List.of()));
  }

  @Test
  void markdownEscapesPipesAndMarksClassLevel() {
    String md =
        Reporter.markdown(
            List.of(new Finding("SK091-R04", "a|b/CTest.java", 3, "", "cause", "fix")));
    assertTrue(md.contains("| SK091-R04 | a&#124;b/CTest.java:3 | - | cause | fix |"), md);
  }

  @Test
  void jsonSeparatesSeveralFindings() {
    Finding one = new Finding("SK091-R01", "A.java", 1, "m", "x", "y");
    Finding two = new Finding("SK091-R02", "A.java", 2, "m", "x", "y");
    String json = Reporter.json(List.of(one, two));
    assertTrue(json.contains("    }," + LF + "    {"), json);
    assertTrue(json.contains(Q + "total" + Q + ": 2"));
  }

  @Test
  void exceptionKeepsCodeAndClipsMessage() {
    TriageException error = new TriageException("code-x", "x".repeat(300));
    assertEquals("code-x", error.code());
    assertEquals(200, error.getMessage().length());
    TriageException withCause =
        new TriageException("code-y", "short", new IllegalStateException("boom"));
    assertEquals("short", withCause.getMessage());
    assertEquals("boom", withCause.getCause().getMessage());
  }
}
