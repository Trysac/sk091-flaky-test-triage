package io.github.trysac.flaky_test_triage;

import java.util.List;

/** Renders findings as JSON or Markdown. Output is deterministic and uses LF line endings. */
final class Reporter {
  private static final char LF = 10;
  private static final char QUOTE = 34;
  private static final char BACKSLASH = 92;
  private static final String OUTER = "  ";
  private static final String INNER = "      ";

  private Reporter() {}

  static String json(List<Finding> findings) {
    StringBuilder sb = new StringBuilder();
    sb.append('{').append(LF);
    key(sb, OUTER, "tool");
    quoted(sb, "flaky-triage");
    sb.append(',').append(LF);
    key(sb, OUTER, "total");
    sb.append(findings.size()).append(',').append(LF);
    key(sb, OUTER, "findings");
    if (findings.isEmpty()) {
      sb.append("[]").append(LF);
    } else {
      sb.append('[').append(LF);
      for (int i = 0; i < findings.size(); i++) {
        Finding f = findings.get(i);
        sb.append("    {").append(LF);
        key(sb, INNER, "rule");
        quoted(sb, f.rule());
        sb.append(',').append(LF);
        key(sb, INNER, "file");
        quoted(sb, f.file());
        sb.append(',').append(LF);
        key(sb, INNER, "line");
        sb.append(f.line()).append(',').append(LF);
        key(sb, INNER, "method");
        if (f.method().isEmpty()) {
          sb.append("null");
        } else {
          quoted(sb, f.method());
        }
        sb.append(',').append(LF);
        key(sb, INNER, "message");
        quoted(sb, f.message());
        sb.append(',').append(LF);
        key(sb, INNER, "fix");
        quoted(sb, f.fix());
        sb.append(LF);
        sb.append("    }");
        if (i < findings.size() - 1) {
          sb.append(',');
        }
        sb.append(LF);
      }
      sb.append("  ]").append(LF);
    }
    sb.append('}').append(LF);
    return sb.toString();
  }

  static String markdown(List<Finding> findings) {
    StringBuilder sb = new StringBuilder();
    sb.append("# Flaky test triage").append(LF).append(LF);
    sb.append("Findings: ").append(findings.size()).append(LF).append(LF);
    if (findings.isEmpty()) {
      sb.append("No findings.").append(LF);
      return sb.toString();
    }
    sb.append("| Rule | Location | Method | Cause | Minimal fix |").append(LF);
    sb.append("|---|---|---|---|---|").append(LF);
    for (Finding f : findings) {
      String method = f.method().isEmpty() ? "-" : cell(f.method());
      sb.append("| ").append(f.rule());
      sb.append(" | ").append(cell(f.file() + ":" + f.line()));
      sb.append(" | ").append(method);
      sb.append(" | ").append(cell(f.message()));
      sb.append(" | ").append(cell(f.fix()));
      sb.append(" |").append(LF);
    }
    return sb.toString();
  }

  private static String cell(String text) {
    return text.replace("|", "&#124;").replace(LF, ' ');
  }

  private static void key(StringBuilder sb, String indent, String name) {
    sb.append(indent);
    quoted(sb, name);
    sb.append(": ");
  }

  private static void quoted(StringBuilder sb, String text) {
    sb.append(QUOTE);
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      if (c == QUOTE || c == BACKSLASH) {
        sb.append(BACKSLASH).append(c);
      } else if (c == 10) {
        sb.append(BACKSLASH).append('n');
      } else if (c == 13) {
        sb.append(BACKSLASH).append('r');
      } else if (c == 9) {
        sb.append(BACKSLASH).append('t');
      } else if (c < 32) {
        sb.append(BACKSLASH)
            .append('u')
            .append(String.format(java.util.Locale.ROOT, "%04x", (int) c));
      } else {
        sb.append(c);
      }
    }
    sb.append(QUOTE);
  }
}
