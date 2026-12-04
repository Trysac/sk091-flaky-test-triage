package io.github.trysac.flaky_test_triage;

/** Catalogue of the rules. */
enum Rule {
  R01(
      "SK091-R01",
      "Thread.sleep used as synchronization",
      "Wait for the condition (latch, future or polling with a timeout) instead of sleeping."),
  R02(
      "SK091-R02",
      "Test depends on the wall clock",
      "Inject a java.time.Clock (Clock.fixed in tests) and pass it to the code under test."),
  R03(
      "SK091-R03",
      "Randomness without a fixed seed",
      "Use a fixed seed such as new Random(42), or inject the random source."),
  R04(
      "SK091-R04",
      "Mutable static state shared between tests",
      "Make the field final and immutable, or create the state per test in @BeforeEach."),
  R05(
      "SK091-R05",
      "Test depends on execution order",
      "Make every test self-contained, remove the ordering annotation, build state in @BeforeEach."),
  R06(
      "SK091-R06",
      "Test uses a real external resource",
      "Use port 0, a fake or in-memory server and @TempDir instead of fixed ports, hosts and paths."),
  R07(
      "SK091-R07",
      "Order asserted on HashMap or HashSet iteration",
      "Use LinkedHashMap, LinkedHashSet or TreeMap, compare as sets, or sort before asserting.");

  private final String id;
  private final String title;
  private final String fix;

  Rule(String id, String title, String fix) {
    this.id = id;
    this.title = title;
    this.fix = fix;
  }

  String id() {
    return id;
  }

  String title() {
    return title;
  }

  String fix() {
    return fix;
  }
}
