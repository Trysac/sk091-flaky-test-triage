package io.github.trysac.flaky_test_triage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

/** Finds test sources under a path, applies the optional test selection and analyzes them. */
final class SourceScanner {
  static final long MAX_FILE_BYTES = 1_000_000L;
  static final int MAX_FILES = 5_000;
  static final int MAX_LIST_ENTRIES = 10_000;

  private static final String SUFFIX = ".java";
  private static final Comparator<Finding> ORDER =
      Comparator.comparing(Finding::file)
          .thenComparingInt(Finding::line)
          .thenComparing(Finding::rule);

  private SourceScanner() {}

  /** Classes selected as a whole and classes selected by method. */
  private record Selection(Set<String> classes, Map<String, Set<String>> methods) {
    boolean includes(String cls) {
      return classes.contains(cls) || methods.containsKey(cls);
    }

    boolean includes(String cls, String method) {
      return classes.contains(cls)
          || method.isEmpty()
          || methods.getOrDefault(cls, Set.of()).contains(method);
    }
  }

  static List<Finding> scan(Path root, Path testsList) {
    Selection selection = testsList == null ? null : loadSelection(testsList);
    List<Path> files = collect(root);
    boolean single = Files.isRegularFile(root);
    List<Finding> all = new ArrayList<>();
    for (Path file : files) {
      String cls = className(file);
      if (selection != null && !selection.includes(cls)) {
        continue;
      }
      for (Finding finding : Analyzer.analyze(display(root, file, single), read(file))) {
        if (selection == null || selection.includes(cls, finding.method())) {
          all.add(finding);
        }
      }
    }
    all.sort(ORDER);
    return List.copyOf(all);
  }

  private static List<Path> collect(Path root) {
    if (Files.isRegularFile(root)) {
      if (!root.getFileName().toString().endsWith(SUFFIX)) {
        throw new TriageException("usage", "not a Java source file: " + root.getFileName());
      }
      return List.of(root);
    }
    if (!Files.isDirectory(root)) {
      throw new TriageException("not-found", "path not found: " + root);
    }
    try (Stream<Path> walk = Files.walk(root)) {
      List<Path> found =
          walk.filter(p -> Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS))
              .filter(SourceScanner::isTestSource)
              .limit(MAX_FILES + 1L)
              .sorted()
              .toList();
      if (found.size() > MAX_FILES) {
        throw new TriageException("too-many-files", "more than " + MAX_FILES + " test files");
      }
      return found;
    } catch (IOException | UncheckedIOException e) {
      throw new TriageException("io-error", "cannot walk directory: " + root, e);
    }
  }

  private static boolean isTestSource(Path path) {
    String name = path.getFileName().toString();
    return name.endsWith("Test.java") || name.endsWith("Tests.java");
  }

  private static String display(Path root, Path file, boolean single) {
    if (single) {
      return file.getFileName().toString();
    }
    List<String> parts = new ArrayList<>();
    for (Path part : root.relativize(file)) {
      parts.add(part.toString());
    }
    return String.join("/", parts);
  }

  private static String className(Path file) {
    String name = file.getFileName().toString();
    return name.substring(0, name.length() - SUFFIX.length());
  }

  private static String read(Path file) {
    try {
      if (Files.size(file) > MAX_FILE_BYTES) {
        throw new TriageException(
            "file-too-large", "file exceeds " + MAX_FILE_BYTES + " bytes: " + file.getFileName());
      }
      return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new TriageException("io-error", "cannot read file: " + file.getFileName(), e);
    }
  }

  private static Selection loadSelection(Path list) {
    List<String> lines = read(list).lines().toList();
    Set<String> classes = new TreeSet<>();
    Map<String, Set<String>> methods = new TreeMap<>();
    int entries = 0;
    for (int i = 0; i < lines.size(); i++) {
      String entry = lines.get(i).strip();
      if (entry.isEmpty() || entry.startsWith("#")) {
        continue;
      }
      entries++;
      if (entries > MAX_LIST_ENTRIES) {
        throw new TriageException(
            "list-too-long", "tests list has more than " + MAX_LIST_ENTRIES + " entries");
      }
      int hash = entry.indexOf('#');
      String cls = simpleName(hash < 0 ? entry : entry.substring(0, hash));
      String method = hash < 0 ? "" : stripParens(entry.substring(hash + 1).strip());
      if (cls.isEmpty()) {
        throw new TriageException(
            "bad-tests-list", "tests list line " + (i + 1) + " has no class name");
      }
      if (method.isEmpty()) {
        classes.add(cls);
      } else {
        methods.computeIfAbsent(cls, k -> new TreeSet<>()).add(method);
      }
    }
    return new Selection(classes, methods);
  }

  private static String simpleName(String text) {
    String name = text.strip();
    if (name.endsWith(SUFFIX)) {
      name = name.substring(0, name.length() - SUFFIX.length());
    }
    return name.substring(name.lastIndexOf('.') + 1);
  }

  private static String stripParens(String text) {
    return text.endsWith("()") ? text.substring(0, text.length() - 2) : text;
  }
}
