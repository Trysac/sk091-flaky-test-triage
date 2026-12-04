# Quarantine flow

Use only when the fix cannot land in the same change.

1. Confirm the cause and write it in the report.
2. Disable the test with a reason, the rule id and two dates (quarantined, fix by):

   ```java
   @Disabled("flaky SK091-R03, quarantined 2026-01-15, fix by 2026-02-15")
   ```

3. Add a row to the tracking table in `templates/report.md` with an owner.
4. Review the table every week; a quarantine older than 30 days is escalated, not extended.
5. When the fix lands, remove `@Disabled` and the row in the same change.
