# Catalogue of causes

Use as a checklist while reading a flaky test.

- [ ] SK091-R01 timing: `Thread.sleep` or `TimeUnit.X.sleep` used to wait for another thread or an
      async result.
- [ ] SK091-R02 time: `now()`, `new Date()`, `System.currentTimeMillis()` in code or assertions.
- [ ] SK091-R03 randomness: `new Random()` without a seed, `Math.random()`,
      `ThreadLocalRandom`, `UUID.randomUUID()` feeding an assertion.
- [ ] SK091-R04 shared state: mutable `static` fields, or static collections that tests fill.
- [ ] SK091-R05 ordering: `@TestMethodOrder`, `@Order`, or a test that needs another test first.
- [ ] SK091-R06 I/O: real network, a fixed port, or an absolute path.
- [ ] SK091-R07 iteration order: `HashMap` or `HashSet` content compared in order.

Also ask: does it fail only in CI (slower machine, parallel run, other time zone, other order)?
