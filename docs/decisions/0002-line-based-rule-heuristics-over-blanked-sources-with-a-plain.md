# Line-based rule heuristics over blanked sources, with a plain classpath entry point

Status: accepted (generated, pending human review)

## Context

The tool must diagnose flaky Java tests from uncompiled sources, deterministically, with no network, no environment reads and no execution of the analysed code. The pom is factory-owned and defines no jar manifest or extra dependencies, and no Java parser is allowed.

## Decision

Blank comments and string contents with a small state machine (keeping line structure), then match each line against per-rule regular expressions. A brace tracker maps each line to its enclosing test method so that Class#method entries in --tests are honoured. R04 checks modifier tokens, not substrings, so names such as finalCount are not mistaken for final. Reports are written by hand in a fixed order (file, line, rule). The CLI is a real entry point (Main) run with java -cp target/classes.

## Consequences

No dependencies and fast, byte-stable output. Heuristics can miss multi-line declarations or flag harmless lines; each caveat is documented in docs/rules.md. R07 is paired per method rather than per variable. Packaging a runnable jar would need a human change to pom.xml.
