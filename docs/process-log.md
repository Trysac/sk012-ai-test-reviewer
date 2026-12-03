# Process log

## Time

- Start: 2026-12-03T01:59:00Z
- End: 2026-12-03T02:12:18Z
- Total: wall clock across one context reset; most of it was writing the analyzer and fixtures

## Tokens

Built inline by the orchestrator session, without a builder agent. Estimate, not a measurement: about 160,000 tokens of model output and context reads across about 75 tool calls, spread over a context reset.

## Errors, causes and fixes

| Step | Error | Cause | Fix |
|---|---|---|---|
| analyzer | line lookup scanned the whole file for each finding | `offsetOfLine` walked the text from the start | precomputed line starts in `Source` with `offsetOf` |
| fixtures | the R08 positive fixture raised R02 instead | expected and actual were the same expression, which R02 claims first | changed the fixture to compute the expectation with a different call |
| smoke run | `/c/Program: No such file or directory` for every run | the java path with spaces was stored in a variable and expanded unquoted | wrapped the call in a shell function with a quoted path |
| lite script | `assertEquals("a", "b")` would read as a tautology | string contents are blanked before matching, so both sides became `""` | R02 must match on both the cleaned line and the raw line |
| lite fixture | a nested-call tautology in TypeScript was not flagged | the `expect(...)` pattern does not cross nested parentheses | documented as a limit; fixture uses plain identifiers |

## Decisions

- Plain `kotlinc` and a self-written harness instead of Gradle and JUnit: no dependency download, about 15 s for the whole check.
- The scanner reads text with comment and string masking instead of a Kotlin or Java parser, so one code path serves Kotlin, Java, Kotest and Go.
- JaCoCo XML is read with regular expressions so the DOCTYPE is never resolved; a file without `<report` exits 2.
- Fake coverage is reported per test file, because JaCoCo does not record which test covered which line.
- The class under test comes from the test file name; R04 and R08 depend on it, and Go has none.
- The lite skill covers R01, R02 and R07 in POSIX awk and adds TypeScript and JavaScript; the rest needs the CLI or the pro pack.

## Verification

- `sh scripts/check.sh` green: build, harness 52 of 52, exit codes 0/1/2, determinism over all of `testdata`, lite script checks.
- The seven minimum cases of the spec are harness checks (case 1 to case 7).
- `accept.py` checks 2 to 5: see the batch status file.
