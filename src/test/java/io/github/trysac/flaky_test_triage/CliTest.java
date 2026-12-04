package io.github.trysac.flaky_test_triage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** End-to-end tests of the command line over the fixtures. */
class CliTest {
  private static final String Q = Character.toString(34);
  private static final String LF = Character.toString(10);
  private static final Path FIXTURES = Path.of("src", "test", "resources", "fixtures");

  @TempDir Path tmp;

  private record Result(int code, String out, String err) {}

  private static Result run(String... args) {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ByteArrayOutputStream err = new ByteArrayOutputStream();
    int code;
    try (PrintStream printOut = new PrintStream(out, true, StandardCharsets.UTF_8);
        PrintStream printErr = new PrintStream(err, true, StandardCharsets.UTF_8)) {
      code = Cli.run(args, printOut, printErr);
    }
    return new Result(
        code, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
  }

  /** Copies a fixture folder into the temp dir, restoring the real names (drops the .txt). */
  private Path stage(String rule, String kind) throws IOException {
    Path source = FIXTURES.resolve(rule).resolve(kind);
    Path target = tmp.resolve(rule + "-" + kind);
    List<Path> entries;
    try (Stream<Path> walk = Files.walk(source)) {
      entries = walk.toList();
    }
    for (Path entry : entries) {
      String rel = source.relativize(entry).toString();
      if (rel.endsWith(".txt")) {
        rel = rel.substring(0, rel.length() - ".txt".length());
      }
      Path dest = target.resolve(rel);
      if (Files.isDirectory(entry)) {
        Files.createDirectories(dest);
      } else {
        Files.copy(entry, dest);
      }
    }
    return target;
  }

  @ParameterizedTest
  @ValueSource(strings = {"R01", "R02", "R03", "R04", "R05", "R06", "R07"})
  void positiveFixtureReportsTheRule(String rule) throws IOException {
    Result result = run("scan", stage(rule, "pos").toString(), "--format", "json");
    assertEquals(1, result.code());
    assertTrue(
        result.out().contains(Q + "rule" + Q + ": " + Q + "SK091-" + rule + Q), result.out());
    assertEquals("", result.err());
  }

  @ParameterizedTest
  @ValueSource(strings = {"R01", "R02", "R03", "R04", "R05", "R06", "R07"})
  void negativeFixtureIsClean(String rule) throws IOException {
    Result result = run("scan", stage(rule, "neg").toString(), "--format", "json");
    assertEquals(0, result.code(), result.out());
    assertTrue(result.out().contains(Q + "total" + Q + ": 0"));
    assertEquals("", result.err());
  }

  @Test
  void jsonOutputIsExact() throws IOException {
    String expected =
        String.join(
                    LF,
                    "{",
                    "  'tool': 'flaky-triage',",
                    "  'total': 1,",
                    "  'findings': [",
                    "    {",
                    "      'rule': 'SK091-R01',",
                    "      'file': 'SleepTest.java',",
                    "      'line': 7,",
                    "      'method': 'waits',",
                    "      'message': 'Thread.sleep used as synchronization',",
                    "      'fix': 'Wait for the condition (latch, future or polling with a timeout)"
                        + " instead of sleeping.'",
                    "    }",
                    "  ]",
                    "}")
                .replace("'", Q)
            + LF;
    assertEquals(expected, run("scan", stage("R01", "pos").toString()).out());
  }

  @Test
  void markdownOutput() throws IOException {
    Result found = run("scan", stage("R01", "pos").toString(), "--format", "md");
    assertEquals(1, found.code());
    assertTrue(
        found
            .out()
            .contains(
                "| SK091-R01 | SleepTest.java:7 | waits | Thread.sleep used as synchronization |"),
        found.out());
    Result clean = run("scan", stage("R01", "neg").toString(), "--format", "md");
    assertEquals(0, clean.code());
    assertTrue(clean.out().contains("No findings."));
  }

  @Test
  void outputIsIdenticalAcrossRuns() throws IOException {
    for (String rule : List.of("R01", "R02", "R03", "R04", "R05", "R06", "R07")) {
      stage(rule, "pos");
    }
    Result first = run("scan", tmp.toString());
    Result second = run("scan", tmp.toString());
    assertEquals(1, first.code());
    assertEquals(first, second);
    for (String rule : List.of("R01", "R02", "R03", "R04", "R05", "R06", "R07")) {
      assertTrue(first.out().contains("SK091-" + rule), rule);
    }
    assertTrue(first.out().indexOf("R01-pos/") < first.out().indexOf("R02-pos/"));
  }

  @Test
  void singleFileCanBeScanned() throws IOException {
    Path file = stage("R03", "pos").resolve("RandomTest.java");
    Result result = run("scan", file.toString(), "--format", "md");
    assertEquals(1, result.code());
    assertTrue(result.out().contains("RandomTest.java:8"), result.out());
  }

  @Test
  void testsListSelectsMethodsAndClasses() throws IOException {
    Path root = Files.createDirectories(tmp.resolve("suite"));
    Files.writeString(
        root.resolve("SleepTest.java"),
        String.join(
                LF,
                "class SleepTest {",
                "  void slowOne() { Thread.sleep(1); }",
                "  void slowTwo() { Thread.sleep(2); }",
                "}")
            + LF);
    Files.writeString(
        root.resolve("ClockTest.java"),
        "class ClockTest { void c() { Object d = new Date(); } }" + LF);
    Path list = tmp.resolve("list.txt");

    Files.writeString(
        list, String.join(LF, "# one method", "", "com.acme.SleepTest#slowOne()") + LF);
    Result one = run("scan", root.toString(), "--tests", list.toString());
    assertEquals(1, one.code());
    assertTrue(one.out().contains(Q + "method" + Q + ": " + Q + "slowOne" + Q));
    assertFalse(one.out().contains("slowTwo"));
    assertFalse(one.out().contains("ClockTest"));

    Files.writeString(list, "SleepTest" + LF);
    Result whole = run("scan", root.toString(), "--tests", list.toString());
    assertTrue(whole.out().contains("slowOne") && whole.out().contains("slowTwo"));
    assertFalse(whole.out().contains("ClockTest"));

    Files.writeString(list, "ClockTest#c" + LF + "SleepTest#slowTwo" + LF);
    Result both = run("scan", root.toString(), "--tests", list.toString());
    assertTrue(both.out().contains("ClockTest") && both.out().contains("slowTwo"));
    assertFalse(both.out().contains("slowOne"));

    Files.writeString(list, "OtherTest" + LF);
    assertEquals(0, run("scan", root.toString(), "--tests", list.toString()).code());
  }

  @Test
  void usageErrorsExitTwo() {
    List<String[]> cases =
        List.of(
            new String[] {},
            new String[] {"nope"},
            new String[] {"scan"},
            new String[] {"scan", "a", "b"},
            new String[] {"scan", "--bogus"},
            new String[] {"scan", "x", "--format"},
            new String[] {"scan", "x", "--format", "xml"},
            new String[] {"scan", "x", "--tests"});
    for (String[] args : cases) {
      Result result = run(args);
      assertEquals(2, result.code(), String.join(" ", args));
      assertTrue(result.err().contains("error[usage]"), result.err());
      assertEquals("", result.out());
    }
  }

  @Test
  void inputErrorsExitTwo() throws IOException {
    Result missing = run("scan", tmp.resolve("missing").toString());
    assertEquals(2, missing.code());
    assertTrue(missing.err().contains("error[not-found]"));

    Path notes = tmp.resolve("notes.txt");
    Files.writeString(notes, "x");
    Result notJava = run("scan", notes.toString());
    assertEquals(2, notJava.code());
    assertTrue(notJava.err().contains("error[usage]"));

    Result noList = run("scan", tmp.toString(), "--tests", tmp.resolve("absent.txt").toString());
    assertEquals(2, noList.code());
    assertTrue(noList.err().contains("error[io-error]"));

    Path badList = tmp.resolve("bad.txt");
    Files.writeString(badList, "  .java" + LF);
    Result bad = run("scan", tmp.toString(), "--tests", badList.toString());
    assertEquals(2, bad.code());
    assertTrue(bad.err().contains("error[bad-tests-list]"));

    Path longList = tmp.resolve("long.txt");
    Files.writeString(longList, ("ATest" + LF).repeat(SourceScanner.MAX_LIST_ENTRIES + 1));
    Result tooLong = run("scan", tmp.toString(), "--tests", longList.toString());
    assertEquals(2, tooLong.code());
    assertTrue(tooLong.err().contains("error[list-too-long]"));
  }

  @Test
  void oversizedFileIsRejected() throws IOException {
    Path dir = Files.createDirectories(tmp.resolve("big"));
    Files.write(dir.resolve("BigTest.java"), new byte[(int) SourceScanner.MAX_FILE_BYTES + 1]);
    Result result = run("scan", dir.toString());
    assertEquals(2, result.code());
    assertTrue(result.err().contains("error[file-too-large]"), result.err());
  }

  @Test
  void onlyTestSourcesAreScanned() throws IOException {
    Path dir = Files.createDirectories(tmp.resolve("main"));
    Files.writeString(dir.resolve("Helper.java"), "class Helper { void a() { Thread.sleep(1); } }");
    assertEquals(0, run("scan", dir.toString()).code());
  }

  @Test
  void helpPrintsUsage() {
    Result result = run("--help");
    assertEquals(0, result.code());
    assertTrue(result.out().contains("usage: flaky-triage scan"));
  }
}
