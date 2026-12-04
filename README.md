# flaky-test-triage

Diagnose flaky Java tests by cause: timing, shared state, ordering, randomness, time and I/O.
`flaky-triage` reads `*Test.java` sources and reports each probable cause with a minimal fix.
It never compiles, runs or repeats tests, makes no network calls and reads no environment.
Use it on your own code.

## Install

Requires JDK 21 and Maven.

```sh
mvn -q compile
alias flaky-triage='java -cp target/classes io.github.trysac.flaky_test_triage.Main'
```

The free Lite skill in `skill/flaky-test-triage/` needs no build: it is POSIX sh and awk.

## Usage

```sh
flaky-triage scan <path> [--tests list.txt] [--format json|md]
```

`<path>` is a folder or one `.java` file. `--tests` limits the scan to the classes or
`Class#method` entries in the list (one per line, `#` starts a comment line).
`--format` is `json` (default) or `md`.

```sh
flaky-triage scan SleepTest.java
```

```json
{
  "tool": "flaky-triage",
  "total": 1,
  "findings": [
    {
      "rule": "SK091-R01",
      "file": "SleepTest.java",
      "line": 7,
      "method": "waits",
      "message": "Thread.sleep used as synchronization",
      "fix": "Wait for the condition (latch, future or polling with a timeout) instead of sleeping."
    }
  ]
}
```

| Rule | Cause |
|---|---|
| SK091-R01 | `Thread.sleep` as synchronization |
| SK091-R02 | wall clock (`now()`, `new Date()`) |
| SK091-R03 | randomness without a seed |
| SK091-R04 | mutable static state |
| SK091-R05 | dependence on execution order |
| SK091-R06 | real network, fixed port or fixed path |
| SK091-R07 | order asserted on `HashMap`/`HashSet` |

Details are in `docs/rules.md` and `docs/usage.md`.

## Exit codes

| Code | Meaning |
|---|---|
| 0 | no findings |
| 1 | findings |
| 2 | usage or input error |
