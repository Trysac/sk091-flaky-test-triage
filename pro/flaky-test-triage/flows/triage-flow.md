# Triage flow

1. Collect the failing test names or the folder that holds them.
2. Run `sh scripts/triage-pro.sh <path>`; keep the output.
3. For each hit, open the line and decide whether it is on the path that fails.
4. Classify the cause: timing (R01), time (R02), randomness (R03), shared state (R04),
   ordering (R05), I/O (R06), iteration order (R07).
5. If the script finds nothing, read the test for state kept in fields of other classes, parallel
   execution and time zone assumptions, and note the doubt in the report.
6. Pick the recipe in `references/recipes.md` and write the smallest change.
7. Fill `templates/report.md`: one row per test with cause, location, fix and status.
8. Run the changed test many times in your own environment to confirm; this skill does not run tests.
