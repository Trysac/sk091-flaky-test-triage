# Usage

```sh
flaky-triage scan <path> [--tests list.txt] [--format json|md]
flaky-triage --help
```

Build first with `mvn -q compile`, then run the entry point
`io.github.trysac.flaky_test_triage.Main` with `java -cp target/classes`.

## Arguments

- `<path>`: a directory (scanned recursively for `*Test.java` and `*Tests.java`, symbolic links not
  followed) or a single `.java` file.
- `--tests list.txt`: a text file with one entry per line. An entry is a class name (simple or
  qualified) or `Class#method`. Blank lines and lines starting with `#` are ignored. A listed class
  reports all its methods; `Class#method` reports only findings inside that method plus the
  class-level findings (static fields, ordering annotations) of the class. Classes not listed are
  skipped.
- `--format json|md`: report format, `json` by default.

## Output

Findings are ordered by file, line and rule id, so two runs on the same input are byte-identical.
Each finding has the rule id, file (relative to `<path>`, with `/`), line, enclosing method (`null`
in JSON and `-` in Markdown at class level), the cause and the minimal fix.

## Limits

A file larger than 1,000,000 bytes, more than 5,000 test files, or a tests list with more than
10,000 entries is rejected with exit code 2.

## Exit codes

- `0`: no findings.
- `1`: findings.
- `2`: usage error or unreadable input; the error is printed on standard error as
  `error[code]: message`.
