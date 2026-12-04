---
name: flaky-test-triage
description: "Diagnose flaky Java tests by cause: timing, shared state, ordering, randomness, time and I/O. Reads test sources and returns causes with minimal fixes. Does not run tests. Use when a Java test fails intermittently."
---

# Flaky test triage (PRO)

Find why a Java test fails at random by reading its source, and hand back the minimal fix, a
quarantine plan and a report. The skill never runs or repeats tests and reads only the files you
point it at, on your own code.

## When to use

- "This test fails sometimes" or "fix the flaky test".
- `Thread.sleep`, `new Date()` or `Random` without a seed in a test.
- Shared order or static state; failures only in CI.

## Agent flow

1. Receive the test name or the list of tests (`flows/triage-flow.md`).
2. Run `scripts/triage-pro.sh <path>` (rules SK091-R01 to SK091-R07).
3. Classify each hit with `references/recipes.md`, which has a before and after for every rule.
4. Apply the smallest fix: injected clock, wait on a condition, seed, isolation, ordered collection.
5. If the fix cannot land now, follow `flows/quarantine-flow.md` and mark a dated quarantine.
6. Fill `templates/report.md` and deliver it.

## Files

- `references/recipes.md`: every rule with before and after code.
- `flows/`: step-by-step flows for triage and for quarantine.
- `examples/before-after.md`: complete pairs.
- `test-cases/cases.md`: inputs with the findings the scripts must print.
- `templates/report.md`: report and quarantine tracking template.

## Run the scripts

```sh
sh scripts/triage-pro.sh src/test/java
```

Output is `file:line: RULE message`; exit 0 clean, 1 findings, 2 usage error. The scripts are line
based: R07 is checked per file, so confirm each hit by reading the test.
