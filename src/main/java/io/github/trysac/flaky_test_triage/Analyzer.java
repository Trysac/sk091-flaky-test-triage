package io.github.trysac.flaky_test_triage;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rule-based analysis of one Java test source. The source is never compiled or executed: comments
 * and string contents are blanked, then each line is matched against the rule heuristics.
 */
public final class Analyzer {
  /** Largest source accepted by {@link #analyze}, in characters. */
  public static final int MAX_SOURCE_CHARS = 1_000_000;

  private static final String Q = String.valueOf((char) 34);
  private static final String W = "(?<![A-Za-z0-9_$])";
  private static final String E = "(?![A-Za-z0-9_$])";
  private static final String S = "[ ]*";
  private static final String DOT = S + "[.]" + S;
  private static final String OPEN = S + "[(]";
  private static final String EMPTY_CALL = S + "[(]" + S + "[)]";

  private static final Pattern NEWLINE = Pattern.compile(String.valueOf((char) 10));
  private static final Pattern WS = Pattern.compile("[ ]+");
  private static final Pattern ANNOTATION = Pattern.compile("@[A-Za-z0-9_$.]+(?:[(][^()]*[)])?");
  private static final Pattern CLASS_HEADER =
      Pattern.compile("(?:^|[ ])(?:class|interface|enum|record)[ ]");
  private static final Pattern METHOD_HEADER =
      Pattern.compile(
          "([A-Za-z_$][A-Za-z0-9_$]*)" + S + "[(][^()]*[)]" + S + "(?:throws[^{}()]*)?$");
  private static final Pattern MUTABLE_NEW =
      Pattern.compile(
          W
              + "new[ ]+(?:ArrayList|HashMap|HashSet|LinkedList|LinkedHashMap|LinkedHashSet|TreeMap"
              + "|TreeSet|ConcurrentHashMap|AtomicInteger|AtomicLong|AtomicBoolean|StringBuilder)"
              + E);
  private static final Set<String> CONTROL =
      Set.of("if", "for", "while", "switch", "catch", "synchronized", "try", "else", "do");
  private static final Set<String> MODIFIERS =
      Set.of("public", "private", "protected", "static", "final", "transient", "volatile");
  private static final Set<String> NOT_FIELD =
      Set.of("class", "interface", "enum", "record", "import", "return", "new", "package");

  private static final List<Pattern> SLEEP =
      List.of(
          p(W + "Thread" + DOT + "sleep" + OPEN),
          p(W + "TimeUnit" + DOT + "[A-Z_]+" + DOT + "sleep" + OPEN));
  private static final List<Pattern> CLOCK =
      List.of(
          p(
              W
                  + "(?:LocalDateTime|LocalDate|LocalTime|Instant|ZonedDateTime|OffsetDateTime"
                  + "|OffsetTime|Year|YearMonth|MonthDay)"
                  + DOT
                  + "now"
                  + EMPTY_CALL),
          p(W + "new[ ]+Date" + EMPTY_CALL),
          p(W + "System" + DOT + "(?:currentTimeMillis|nanoTime)" + OPEN),
          p(W + "Clock" + DOT + "system(?:UTC|DefaultZone)" + OPEN));
  private static final List<Pattern> RANDOM =
      List.of(
          p(W + "new[ ]+(?:java[.]util[.])?Random" + EMPTY_CALL),
          p(W + "Math" + DOT + "random" + OPEN),
          p(W + "ThreadLocalRandom" + DOT + "current" + OPEN),
          p(W + "UUID" + DOT + "randomUUID" + OPEN));
  private static final Pattern ORDER_ANNOTATION =
      p("@" + S + "(?:TestMethodOrder|FixMethodOrder|Order)" + E);
  private static final List<Pattern> EXTERNAL =
      List.of(
          p(W + "new[ ]+ServerSocket" + OPEN + S + "[1-9][0-9]*" + S + "[)]"),
          p(W + "new[ ]+Socket" + OPEN),
          p(W + "new[ ]+URL" + OPEN),
          p(W + "HttpClient" + DOT + "new[A-Za-z]*" + OPEN),
          p(W + "URI" + DOT + "create" + OPEN + S + Q + "https?://"),
          p(
              W
                  + "(?:new[ ]+(?:File|FileReader|FileInputStream|FileWriter|FileOutputStream)"
                  + "|Paths"
                  + DOT
                  + "get|Path"
                  + DOT
                  + "of)"
                  + OPEN
                  + S
                  + Q
                  + "(?:/|[A-Za-z]:)"),
          p(Q + "[^" + Q + "]*(?:localhost|127[.]0[.]0[.]1):[0-9]+"));
  private static final Pattern HASH = p(W + "Hash(?:Map|Set)" + E);
  private static final List<Pattern> ORDERED_ASSERT =
      List.of(
          p(
              W
                  + "(?:assertIterableEquals|assertArrayEquals|containsExactly"
                  + "|containsExactlyElementsOf)"
                  + OPEN),
          p(W + "assertEquals" + OPEN + S + "(?:List|Arrays)" + DOT + "(?:of|asList)" + OPEN));

  private Analyzer() {}

  private static Pattern p(String regex) {
    return Pattern.compile(regex);
  }

  /**
   * Analyzes one test source.
   *
   * @param file display name of the file, copied into each finding
   * @param source the Java source text
   * @return the findings ordered by line, then by rule id
   * @throws TriageException with code {@code source-too-large} above {@link #MAX_SOURCE_CHARS}
   * @throws NullPointerException when an argument is null
   */
  public static List<Finding> analyze(String file, String source) {
    if (source.length() > MAX_SOURCE_CHARS) {
      throw new TriageException(
          "source-too-large", "source exceeds " + MAX_SOURCE_CHARS + " characters");
    }
    String[] views = Stripper.strip(source);
    String[] kept = NEWLINE.split(views[0], -1);
    String[] code = NEWLINE.split(views[1], -1);
    String[] methods = methodsByLine(code);
    List<Finding> out = new ArrayList<>();
    boolean classHash = false;
    Set<String> hashMethods = new HashSet<>();
    for (int i = 0; i < code.length; i++) {
      String c = code[i];
      if (c.isBlank() || c.stripLeading().startsWith("import ")) {
        continue;
      }
      String m = methods[i];
      int line = i + 1;
      if (any(SLEEP, c)) {
        add(out, file, line, m, Rule.R01);
      }
      if (any(CLOCK, c)) {
        add(out, file, line, m, Rule.R02);
      }
      if (any(RANDOM, c)) {
        add(out, file, line, m, Rule.R03);
      }
      if (m.isEmpty() && mutableStatic(c)) {
        add(out, file, line, m, Rule.R04);
      }
      if (ORDER_ANNOTATION.matcher(c).find()) {
        add(out, file, line, m, Rule.R05);
      }
      if (any(EXTERNAL, kept[i])) {
        add(out, file, line, m, Rule.R06);
      }
      if (HASH.matcher(c).find()) {
        if (m.isEmpty()) {
          classHash = true;
        } else {
          hashMethods.add(m);
        }
      }
      boolean hashed = classHash || hashMethods.contains(m);
      if (!m.isEmpty() && hashed && any(ORDERED_ASSERT, c)) {
        add(out, file, line, m, Rule.R07);
      }
    }
    return List.copyOf(out);
  }

  private static boolean any(List<Pattern> patterns, String text) {
    for (Pattern pattern : patterns) {
      if (pattern.matcher(text).find()) {
        return true;
      }
    }
    return false;
  }

  private static void add(List<Finding> out, String file, int line, String method, Rule rule) {
    out.add(new Finding(rule.id(), file, line, method, rule.title(), rule.fix()));
  }

  private static boolean mutableStatic(String line) {
    String t = ANNOTATION.matcher(line).replaceAll(" ").strip();
    int end = -1;
    for (int i = 0; i < t.length() && end < 0; i++) {
      if ("=;({".indexOf(t.charAt(i)) >= 0) {
        end = i;
      }
    }
    if (end < 0) {
      return false;
    }
    char term = t.charAt(end);
    if (term != '=' && term != ';') {
      return false;
    }
    List<String> tokens = List.of(WS.split(t.substring(0, end).strip()));
    if (!tokens.contains("static") || !MODIFIERS.contains(tokens.get(0))) {
      return false;
    }
    long rest = tokens.stream().filter(x -> !MODIFIERS.contains(x)).count();
    if (rest < 2 || tokens.stream().anyMatch(NOT_FIELD::contains)) {
      return false;
    }
    if (tokens.contains("final")) {
      return term == '=' && MUTABLE_NEW.matcher(t.substring(end)).find();
    }
    return true;
  }

  /**
   * Returns, for each line, the name of the test method the line belongs to, or an empty string.
   */
  private static String[] methodsByLine(String[] code) {
    String[] result = new String[code.length];
    Deque<Character> stack = new ArrayDeque<>();
    StringBuilder header = new StringBuilder();
    int parens = 0;
    String current = "";
    for (int i = 0; i < code.length; i++) {
      String start = current;
      String seen = "";
      String text = code[i];
      for (int j = 0; j < text.length(); j++) {
        char c = text.charAt(j);
        if (c == '(') {
          parens++;
          header.append(c);
        } else if (c == ')') {
          if (parens > 0) {
            parens--;
          }
          header.append(c);
        } else if (parens > 0) {
          header.append(c);
        } else if (c == '{') {
          char kind = 'o';
          String h = header.toString().strip();
          if (CLASS_HEADER.matcher(h).find()) {
            kind = 'c';
          } else if (!stack.isEmpty() && stack.peek() == 'c') {
            Matcher matcher = METHOD_HEADER.matcher(h);
            if (matcher.find() && !CONTROL.contains(matcher.group(1))) {
              kind = 'm';
              current = matcher.group(1);
              seen = current;
            }
          }
          stack.push(kind);
          header.setLength(0);
        } else if (c == '}') {
          if (!stack.isEmpty() && stack.pop() == 'm') {
            current = "";
          }
          header.setLength(0);
        } else if (c == ';') {
          header.setLength(0);
        } else {
          header.append(c);
        }
      }
      header.append(' ');
      String m = current;
      if (m.isEmpty()) {
        m = start;
      }
      if (m.isEmpty()) {
        m = seen;
      }
      result[i] = m;
    }
    return result;
  }
}
