package io.github.trysac.flaky_test_triage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Unit tests of the analyzer rules. */
class AnalyzerTest {
  private static final String Q = Character.toString(34);
  private static final String BS = Character.toString(92);
  private static final String LF = Character.toString(10);
  private static final String CR = Character.toString(13);

  private static List<String> ids(String source) {
    return Analyzer.analyze("ATest.java", source).stream().map(Finding::rule).toList();
  }

  private static List<String> inClass(String body) {
    return ids("class ATest {" + LF + body + LF + "}");
  }

  private static List<String> inMethod(String statement) {
    return inClass("void a() { " + statement + " }");
  }

  @Test
  void sleepGivesR01() {
    assertEquals(List.of("SK091-R01"), inMethod("Thread.sleep(500);"));
    assertEquals(List.of("SK091-R01"), inMethod("TimeUnit.SECONDS.sleep(1);"));
  }

  @Test
  void awaitIsNotSleep() {
    assertTrue(inMethod("latch.await(5, TimeUnit.SECONDS);").isEmpty());
    assertTrue(inMethod("clock.sleepless(5);").isEmpty());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "LocalDateTime.now()",
        "LocalDate.now()",
        "Instant.now()",
        "new Date()",
        "System.currentTimeMillis()",
        "System.nanoTime()",
        "Clock.systemUTC()"
      })
  void clockGivesR02(String expression) {
    assertEquals(List.of("SK091-R02"), inMethod("Object x = " + expression + ";"));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "LocalDateTime.now(clock)",
        "Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)",
        "Instant.EPOCH",
        "new Date(0L)"
      })
  void injectedClockIsClean(String expression) {
    assertTrue(inMethod("Object x = " + expression + ";").isEmpty());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"new Random()", "Math.random()", "ThreadLocalRandom.current()", "UUID.randomUUID()"})
  void unseededRandomGivesR03(String expression) {
    assertEquals(List.of("SK091-R03"), inMethod("Object x = " + expression + ";"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"new Random(42)", "new Random(seed)", "random.nextInt(5)"})
  void seededRandomIsClean(String expression) {
    assertTrue(inMethod("Object x = " + expression + ";").isEmpty());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "private static int counter = 0;",
        "static List<String> names = new ArrayList<>();",
        "static int finalCount = 0;",
        "static String finalName;",
        "public static volatile boolean flag;",
        "private static final List<String> LOG = new ArrayList<>();"
      })
  void mutableStaticGivesR04(String field) {
    assertEquals(List.of("SK091-R04"), inClass(field));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "private static final int LIMIT = 3;",
        "static final String NAME = null;",
        "static final List<String> NAMES = List.of();",
        "static class Helper { }",
        "static void helper() { }",
        "static { }",
        "private int count = 0;",
        "@Mock private static final Object LOCK = new Object();"
      })
  void immutableOrNonFieldStaticIsClean(String member) {
    assertTrue(inClass(member).isEmpty());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "@TestMethodOrder(MethodOrderer.OrderAnnotation.class)",
        "@Order(1)",
        "@FixMethodOrder(MethodSorters.NAME_ASCENDING)"
      })
  void orderAnnotationGivesR05(String annotation) {
    assertEquals(List.of("SK091-R05"), inClass(annotation));
  }

  @ParameterizedTest
  @ValueSource(strings = {"@OrderedThing", "@Test"})
  void otherAnnotationsAreClean(String annotation) {
    assertTrue(inClass(annotation).isEmpty());
  }

  static Stream<String> externals() {
    return Stream.of(
        "new ServerSocket(8080);",
        "new Socket(" + Q + "db" + Q + ", 5432);",
        "new URL(" + Q + "https://example.com/" + Q + ");",
        "HttpClient.newHttpClient();",
        "URI.create(" + Q + "https://example.com/a" + Q + ");",
        "new File(" + Q + "/tmp/x" + Q + ");",
        "Path.of(" + Q + "C:data" + Q + ");",
        "String u = " + Q + "http://localhost:8080/x" + Q + ";");
  }

  static Stream<String> internals() {
    return Stream.of(
        "new ServerSocket(0);",
        "Path.of(" + Q + "data/x" + Q + ");",
        "new File(dir, " + Q + "x" + Q + ");",
        "String u = " + Q + "http://example.com/x" + Q + ";");
  }

  @ParameterizedTest
  @MethodSource("externals")
  void externalResourceGivesR06(String statement) {
    assertEquals(List.of("SK091-R06"), inMethod(statement));
  }

  @ParameterizedTest
  @MethodSource("internals")
  void localResourceIsClean(String statement) {
    assertTrue(inMethod(statement).isEmpty());
  }

  @Test
  void hashOrderAssertionGivesR07() {
    assertEquals(
        List.of("SK091-R07"),
        inClass(
            "void a() { Set<Integer> s = new HashSet<>(List.of(1)); "
                + "assertIterableEquals(List.of(1), s); }"));
    assertEquals(
        List.of("SK091-R07"),
        inClass(
            "void a() { Map<String, Integer> m = new HashMap<>(); "
                + "assertThat(m.keySet()).containsExactly(1); }"));
    assertEquals(
        List.of("SK091-R07"),
        inClass(
            "void a() { Set<Integer> s = new HashSet<>(); "
                + "assertEquals(List.of(1), new ArrayList<>(s)); }"));
    assertEquals(
        List.of("SK091-R07"),
        inClass(
            "Set<String> s = new HashSet<>();" + LF + "void a() { assertIterableEquals(x, s); }"));
  }

  @Test
  void orderedCollectionsOrUnorderedAssertionsAreClean() {
    assertTrue(
        inClass(
                "void a() { Set<Integer> s = new LinkedHashSet<>(); "
                    + "assertIterableEquals(List.of(1), s); }")
            .isEmpty());
    assertTrue(
        inClass("void a() { Set<Integer> s = new HashSet<>(); assertEquals(1, s.size()); }")
            .isEmpty());
    assertTrue(inClass("void a() { assertIterableEquals(x, y); }").isEmpty());
    assertTrue(
        ids(
                "import java.util.HashSet;"
                    + LF
                    + "class ATest { void a() { assertIterableEquals(x, y); } }")
            .isEmpty());
  }

  @Test
  void commentsAndStringsAreIgnored() {
    String source =
        String.join(
            LF,
            "class ATest {",
            "  // Thread.sleep(500);",
            "  /* Thread.sleep(500); */",
            "  String a = " + Q + "Thread.sleep(500);" + Q + ";",
            "  String b = " + Q + "x" + BS + Q + "Thread.sleep(1);" + Q + ";",
            "  String c = " + Q + Q + Q,
            "Thread.sleep(1);",
            Q + Q + Q + ";",
            "}");
    assertTrue(ids(source).isEmpty());
  }

  @Test
  void charLiteralHoldingAQuoteDoesNotOpenAString() {
    String source =
        String.join(
            LF,
            "class ATest {",
            "  char c = '" + Q + "';",
            "  void a() { Thread.sleep(1); }",
            "}");
    assertEquals(List.of("SK091-R01"), ids(source));
  }

  @Test
  void crLfLineEndingsAreAccepted() {
    String source = "class ATest {" + CR + LF + "void a() { Thread.sleep(1); }" + CR + LF + "}";
    assertEquals(List.of("SK091-R01"), ids(source));
  }

  @Test
  void findingsCarryLineMethodMessageAndFix() {
    String source =
        String.join(
            LF,
            "class ATest {",
            "  @Test",
            "  void first() {",
            "    Thread.sleep(500);",
            "  }",
            "  private static int counter;",
            "  @ParameterizedTest",
            "  @ValueSource(strings = {" + Q + "a" + Q + "})",
            "  void second(String s) {",
            "    Runnable r = () -> { Thread.sleep(1); };",
            "  }",
            "}");
    List<Finding> findings = Analyzer.analyze("ATest.java", source);
    List<String> shown =
        findings.stream().map(f -> f.rule() + ":" + f.line() + ":" + f.method()).toList();
    assertEquals(List.of("SK091-R01:4:first", "SK091-R04:6:", "SK091-R01:10:second"), shown);
    assertEquals("Thread.sleep used as synchronization", findings.get(0).message());
    assertEquals("ATest.java", findings.get(0).file());
    assertTrue(findings.get(1).fix().contains("@BeforeEach"));
  }

  @Test
  void oversizedSourceIsRejected() {
    String big = "x".repeat(Analyzer.MAX_SOURCE_CHARS + 1);
    TriageException error =
        assertThrows(TriageException.class, () -> Analyzer.analyze("ATest.java", big));
    assertEquals("source-too-large", error.code());
  }
}
