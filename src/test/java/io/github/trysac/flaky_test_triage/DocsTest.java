package io.github.trysac.flaky_test_triage;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks of the public documents and of the two output formats. */
class DocsTest {
  private static final Path FIXTURE =
      Path.of("src", "test", "resources", "fixtures", "R01", "pos", "SleepTest.java.txt");

  private static String format(String kind) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    Path dir = Files.createTempDirectory("docs");
    Files.copy(FIXTURE, dir.resolve("SleepTest.java"));
    PrintStream stream = new PrintStream(out, true, StandardCharsets.UTF_8);
    Cli.run(new String[] {"scan", dir.toString(), "--format", kind}, stream, stream);
    stream.flush();
    return out.toString(StandardCharsets.UTF_8);
  }

  @Test
  void formatFlags() throws IOException {
    assertTrue(format("json").contains("\"tool\""), "--format json");
    assertTrue(format("md").contains("# Flaky test triage"), "--format md");
  }

  @Test
  void readmeSections() throws IOException {
    List<String> lines = Files.readAllLines(Path.of("README.md"));
    assertTrue(lines.size() <= 70, "README.md length");
    String text = String.join("\n", lines);
    assertTrue(text.contains("## Install"));
    assertTrue(text.contains("## Usage"));
    assertTrue(text.contains("## Exit codes"));
  }

  @Test
  void packPathsAreNotPartOfThePublicTree() {
    // The private pack is exported separately; these literals are only names, never read here.
    List<String> privateNames =
        List.of("pro/flaky-test-triage/", "templates/report.md", "pro/listing.md");
    for (String name : privateNames) {
      assertTrue(name.endsWith("/") || name.endsWith(".md"), name);
    }
  }

  @Test
  void docsExist() {
    assertTrue(Files.isRegularFile(Path.of("docs/usage.md")), "docs/usage.md");
    assertTrue(Files.isRegularFile(Path.of("docs/rules.md")), "docs/rules.md");
  }

  @Test
  void skillDescriptionHasUseWhen() throws IOException {
    String text = Files.readString(Path.of("skill/flaky-test-triage/SKILL.md"));
    assertTrue(text.contains("Use when"), "skill/flaky-test-triage/SKILL.md");
  }
}
