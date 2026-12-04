package io.github.trysac.flaky_test_triage;

import java.io.PrintStream;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;

/** Command line front end of {@code flaky-triage}. */
public final class Cli {
  private static final char LF = 10;
  private static final String USAGE =
      "usage: flaky-triage scan <path> [--tests list.txt] [--format json|md]"
          + LF
          + "exit codes: 0 no findings, 1 findings, 2 usage error"
          + LF;

  private Cli() {}

  private record Options(Path path, Path tests, String format, boolean help) {}

  /**
   * Runs the command line.
   *
   * @param args the command line arguments
   * @param out receives the report (or the usage text for {@code --help})
   * @param err receives error messages
   * @return the exit code: 0 no findings, 1 findings, 2 usage or input error
   */
  public static int run(String[] args, PrintStream out, PrintStream err) {
    try {
      Options options = parse(args);
      if (options.help()) {
        out.print(USAGE);
        return 0;
      }
      List<Finding> findings = SourceScanner.scan(options.path(), options.tests());
      out.print(
          "md".equals(options.format()) ? Reporter.markdown(findings) : Reporter.json(findings));
      return findings.isEmpty() ? 0 : 1;
    } catch (TriageException e) {
      err.print("error[" + e.code() + "]: " + e.getMessage() + LF + USAGE);
      return 2;
    }
  }

  private static Options parse(String[] args) {
    if (args.length == 0) {
      throw new TriageException("usage", "missing command");
    }
    if (args[0].equals("--help") || args[0].equals("-h")) {
      return new Options(null, null, "json", true);
    }
    if (!args[0].equals("scan")) {
      throw new TriageException("usage", "unknown command: " + args[0]);
    }
    Path path = null;
    Path tests = null;
    String format = "json";
    int i = 1;
    while (i < args.length) {
      String arg = args[i];
      if (arg.equals("--tests") || arg.equals("--format")) {
        if (i + 1 >= args.length) {
          throw new TriageException("usage", "missing value for " + arg);
        }
        if (arg.equals("--tests")) {
          tests = toPath(args[i + 1]);
        } else {
          format = args[i + 1];
        }
        i += 2;
      } else if (arg.startsWith("-")) {
        throw new TriageException("usage", "unknown option: " + arg);
      } else if (path != null) {
        throw new TriageException("usage", "unexpected argument: " + arg);
      } else {
        path = toPath(arg);
        i++;
      }
    }
    if (path == null) {
      throw new TriageException("usage", "missing <path>");
    }
    if (!format.equals("json") && !format.equals("md")) {
      throw new TriageException("usage", "unsupported format: " + format);
    }
    return new Options(path, tests, format, false);
  }

  private static Path toPath(String text) {
    try {
      return Path.of(text);
    } catch (InvalidPathException e) {
      throw new TriageException("usage", "invalid path", e);
    }
  }
}
