# PRO rules R01 to R07. Run: awk -v file=<name> -f triage-pro.awk <file>
# Prints file:line: RULE message for each hit. R07 is checked per file.
function report(rule, message) {
  print file ":" lineno ": " rule " " message
}

BEGIN {
  lineno = 0
  hash_seen = 0
}

{
  lineno++
  text = $0
  sub(/[/][/].*/, "", text)
  if (text ~ /^[[:space:]]*import[[:space:]]/) {
    next
  }
  if (text ~ /Thread[[:space:]]*[.][[:space:]]*sleep[[:space:]]*[(]/ || text ~ /TimeUnit[[:space:]]*[.][[:space:]]*[A-Z_]+[[:space:]]*[.][[:space:]]*sleep[[:space:]]*[(]/) {
    report("SK091-R01", "Thread.sleep used as synchronization; wait on a condition instead")
  }
  if (text ~ /(LocalDateTime|LocalDate|LocalTime|Instant|ZonedDateTime|OffsetDateTime)[[:space:]]*[.][[:space:]]*now[[:space:]]*[(][[:space:]]*[)]/ || text ~ /new[[:space:]]+Date[[:space:]]*[(][[:space:]]*[)]/ || text ~ /System[[:space:]]*[.][[:space:]]*(currentTimeMillis|nanoTime)[[:space:]]*[(]/) {
    report("SK091-R02", "test depends on the wall clock; inject a Clock")
  }
  if (text ~ /new[[:space:]]+Random[[:space:]]*[(][[:space:]]*[)]/ || text ~ /Math[[:space:]]*[.][[:space:]]*random[[:space:]]*[(]/ || text ~ /UUID[[:space:]]*[.][[:space:]]*randomUUID[[:space:]]*[(]/) {
    report("SK091-R03", "randomness without a fixed seed; use new Random(42)")
  }
  head = text
  sub(/[=;(].*/, "", head)
  term = substr(text, length(head) + 1, 1)
  if ((term == "=" || term == ";") && head ~ /^[[:space:]]*((public|private|protected|transient|volatile)[[:space:]]+)*static[[:space:]]+[A-Za-z]/ && head !~ /(^|[[:space:]])final([[:space:]]|$)/ && head !~ /static[[:space:]]+(class|interface|enum)/) {
    report("SK091-R04", "mutable static field shared between tests")
  }
  if (text ~ /@(TestMethodOrder|FixMethodOrder|Order)([^A-Za-z0-9_]|$)/) {
    report("SK091-R05", "test depends on execution order")
  }
  if (text ~ /new[[:space:]]+ServerSocket[[:space:]]*[(][[:space:]]*[1-9][0-9]*[[:space:]]*[)]/ || text ~ /new[[:space:]]+Socket[[:space:]]*[(]/ || text ~ /new[[:space:]]+URL[[:space:]]*[(]/ || text ~ /HttpClient[[:space:]]*[.][[:space:]]*new[A-Za-z]*[[:space:]]*[(]/ || text ~ /(new[[:space:]]+File|Paths[.]get|Path[.]of)[[:space:]]*[(][[:space:]]*"(\/|[A-Za-z]:)/) {
    report("SK091-R06", "real external resource; use port 0, a fake or a temp dir")
  }
  if (text ~ /(^|[^A-Za-z0-9_])Hash(Map|Set)([^A-Za-z0-9_]|$)/) {
    hash_seen = 1
  }
  if (hash_seen == 1 && text ~ /(assertIterableEquals|assertArrayEquals|containsExactly)[[:space:]]*[(]/) {
    report("SK091-R07", "order asserted next to a HashMap or HashSet")
  }
}
