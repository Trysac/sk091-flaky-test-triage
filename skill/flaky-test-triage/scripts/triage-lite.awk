# Lite rules R01 to R03. Run: awk -v file=<name> -f triage-lite.awk <file>
# Prints file:line: RULE message for each hit.
function report(rule, message) {
  print file ":" lineno ": " rule " " message
}

BEGIN { lineno = 0 }

{
  lineno++
  text = $0
  sub(/[/][/].*/, "", text)
  if (text ~ /Thread[[:space:]]*[.][[:space:]]*sleep[[:space:]]*[(]/ || text ~ /TimeUnit[[:space:]]*[.][[:space:]]*[A-Z_]+[[:space:]]*[.][[:space:]]*sleep[[:space:]]*[(]/) {
    report("SK091-R01", "Thread.sleep used as synchronization; wait on a condition instead")
  }
  if (text ~ /(LocalDateTime|LocalDate|LocalTime|Instant|ZonedDateTime|OffsetDateTime)[[:space:]]*[.][[:space:]]*now[[:space:]]*[(][[:space:]]*[)]/ || text ~ /new[[:space:]]+Date[[:space:]]*[(][[:space:]]*[)]/ || text ~ /System[[:space:]]*[.][[:space:]]*(currentTimeMillis|nanoTime)[[:space:]]*[(]/) {
    report("SK091-R02", "test depends on the wall clock; inject a Clock")
  }
  if (text ~ /new[[:space:]]+Random[[:space:]]*[(][[:space:]]*[)]/ || text ~ /Math[[:space:]]*[.][[:space:]]*random[[:space:]]*[(]/) {
    report("SK091-R03", "randomness without a fixed seed; use new Random(42)")
  }
}
