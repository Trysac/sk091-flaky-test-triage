# Minimal fixes

- Timing: replace the sleep with a latch, a future with a timeout, or a polling loop that stops as
  soon as the condition holds.
- Time: pass a `java.time.Clock` into the code and use `Clock.fixed(...)` in the test.
- Randomness: use a fixed seed such as `new Random(42)`; log the seed when it must vary.
- Shared state: make the field `final` and immutable, or build it in `@BeforeEach`.
- Ordering: make every test create what it needs; drop the ordering annotation.
- I/O: bind port 0, use `@TempDir`, or a fake server.
- Iteration order: use `LinkedHashMap`, `LinkedHashSet` or `TreeMap`, or compare as sets.

## Temporary quarantine

When the fix cannot land now, disable the test with a reason and a date, and open a task:

```java
@Disabled("flaky SK091-R01, quarantined 2026-01-15, fix by 2026-02-15")
```
