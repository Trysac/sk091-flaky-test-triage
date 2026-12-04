# Listing: flaky-test-triage PRO

For Agensi, PromptBase, Gumroad, Polar.sh and MCP Market.

## Title

Flaky Test Triage PRO: find why a Java test fails at random

## Short description

Diagnose flaky Java tests by cause: timing, shared state, ordering, randomness, time and I/O. Reads test sources and returns causes with minimal fixes. Does not run tests.

## Long description

Teams with JUnit tests that fail at random usually know which tests are flaky; they need to know why and how to fix them. This pack gives an agent a flow that reads the test sources, classifies every probable cause among seven rules (sleep as synchronization, wall clock, unseeded randomness, static state, execution order, real external resources, hash iteration order) and proposes the smallest fix.

Included: the skill, recipes with before and after code for every cause, POSIX sh and awk scripts for all seven rules, a triage flow, a quarantine flow with dated markers, worked examples, test cases with expected findings and a report template with a quarantine tracking table.

## Category

Testing / Developer tools

## Price

USD 9

## Permissions

- Reads: the Java test source files you point it at.
- Writes: nothing by itself; the agent edits tests only when you ask for the fix.
- No network access, no environment variable reads, no binaries.

## Limitations

- Static, line-based heuristics: it can miss a cause or flag a harmless line.
- Does not run or repeat tests, read CI history or rewrite the whole suite.
- Java and JUnit sources only.

## Tags

java, junit, flaky tests, testing, triage, test reliability, quarantine
