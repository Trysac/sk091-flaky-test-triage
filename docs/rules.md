# Rules

Every rule works on the source text only: comments and string contents are blanked, then each line
is matched. Rules are heuristics and can miss a cause or flag a harmless line.

## SK091-R01

- What: `Thread.sleep(...)` or `TimeUnit.X.sleep(...)` in a test.
- Why: a fixed delay is a guess about timing; it fails when the machine is slower.
- Fix: wait for the condition with a latch, a future or polling with a timeout.
- Caveat: a sleep that only simulates work in a fake is flagged too.

## SK091-R02

- What: `now()` without a clock argument on `LocalDateTime`, `LocalDate`, `LocalTime`, `Instant`,
  `ZonedDateTime`, `OffsetDateTime`, `Year`, `YearMonth`; `new Date()`;
  `System.currentTimeMillis()`, `System.nanoTime()`; `Clock.systemUTC()`, `Clock.systemDefaultZone()`.
- Why: results depend on the moment the test runs (midnight, month end, time zone).
- Fix: inject a `java.time.Clock` and use `Clock.fixed` in tests.
- Caveat: measuring elapsed time for a log message is flagged too.

## SK091-R03

- What: `new Random()` without a seed, `Math.random()`, `ThreadLocalRandom.current()`,
  `UUID.randomUUID()`.
- Why: each run sees different values, so a rare value breaks the test.
- Fix: use a fixed seed such as `new Random(42)` or inject the random source.
- Caveat: random identifiers that are never asserted on are flagged too.

## SK091-R04

- What: a class-level field with the `static` modifier and without the `final` modifier, or a
  `static final` field initialised with a mutable collection, builder or atomic.
- Why: state survives between tests, so the result depends on which tests ran before.
- Fix: make the field final and immutable, or create the state per test in `@BeforeEach`.
- Caveat: only single-line declarations are seen; a multi-line declaration is missed.

## SK091-R05

- What: `@TestMethodOrder`, `@FixMethodOrder` or `@Order`.
- Why: tests that need an order depend on state left by other tests.
- Fix: make every test self-contained and remove the ordering annotation.
- Caveat: ordering used only for readable reports is flagged too.

## SK091-R06

- What: `new ServerSocket(<fixed port>)`, `new Socket(`, `new URL(`, `HttpClient.new...`,
  `URI.create` of an http(s) address, a string with `localhost:<port>`, and file or path
  constructors with an absolute path or a drive letter.
- Why: the real network, a taken port or a missing path makes the test fail only on some machines.
- Fix: bind port 0, use a fake or in-memory server and `@TempDir`.
- Caveat: a `Socket` to a local fake server is flagged too.

## SK091-R07

- What: inside a method that uses `HashMap` or `HashSet` (or when one is declared at class level), an
  order-sensitive assertion: `assertIterableEquals`, `assertArrayEquals`, `containsExactly`,
  `containsExactlyElementsOf`, or `assertEquals(List.of(...)` / `assertEquals(Arrays.asList(...)`.
- Why: hash iteration order is not specified and can change between Java versions.
- Fix: use `LinkedHashMap`, `LinkedHashSet` or `TreeMap`, compare as sets, or sort before asserting.
- Caveat: the check is per method, not per variable, so an unrelated ordered assertion in the same
  method is flagged too.
