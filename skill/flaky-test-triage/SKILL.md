---
name: flaky-test-triage
description: "Diagnose flaky Java tests by cause: timing, shared state, ordering, randomness, time and I/O. Reads test sources and returns causes with minimal fixes. Does not run tests. Use when a Java test fails intermittently."
metadata:
  version: "1.0.0"
---

# Flaky test triage (Lite)

Find why a Java test fails at random by reading its source. The skill never runs or repeats tests;
it reads only the files you point it at, on your own code.

## When to use

- "This test fails sometimes" or "fix the flaky test".
- `Thread.sleep`, `new Date()` or an unseeded `Random` in a test.
- Tests that share order or static state.
- Failures that happen only in CI.

## When NOT to use

- Running tests repeatedly to prove flakiness: the skill reads sources and does not run tests; use your CI rerun data.
- Tests in languages other than Java: the patterns target Java tests.
- Weak assertions rather than flakiness: use ai-test-reviewer.
- Production concurrency bugs: use concurrency-review.
- Slow pipelines in general: use gitlab-azure-pipelines-optimizer.

## Agent flow

1. Receive the test name or the list of tests.
2. Run `scripts/triage-lite.sh` on the test sources (rules SK091-R01 to SK091-R03).
3. Read `references/causes.md` and check the other causes (R04 to R07) by reading the code.
4. Classify each probable cause.
5. Propose the minimal fix from `references/fixes.md` (injected clock, wait on a condition, isolation).
6. When the fix is not immediate, mark a temporary quarantine with a date.
7. Deliver the report: cause, location and minimal fix for each test.

## Run the scripts

```sh
sh scripts/triage-lite.sh src/test/java
```

Each finding is printed as `file:line: RULE message`. Exit code 0 means no findings, 1 findings,
2 a usage error. The scripts use only sh, find, sort and awk.

## Limits

The scripts are line based and cover R01 to R03 only. They do not compile code and do not know
which tests are flaky; that comes from you.
