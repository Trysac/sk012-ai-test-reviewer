# Usage

## Build

```
kotlinc src/main/kotlin -include-runtime -d build/ai-test-reviewer.jar
java -jar build/ai-test-reviewer.jar --help
```

`sh scripts/check.sh` does the same, then builds and runs the test harness (`src/test/kotlin`), checks exit codes, determinism and the lite script. If `kotlinc` is not on `PATH`, the script looks for the runtime and Kotlin compiler bundled with an IntelliJ IDEA install under `C:/Program Files/JetBrains`.

## Command

```
ai-test-reviewer scan [--format md|json] [--fail-on error|warn] [--coverage jacoco.xml] [--max-mock-ratio N] <paths...>
ai-test-reviewer --version
ai-test-reviewer --help
```

| flag | default | meaning |
|---|---|---|
| `--format` | `md` | `md` for a Markdown report, `json` for machine use |
| `--fail-on` | `error` | lowest severity that makes the exit code 1 |
| `--coverage` | none | JaCoCo XML report; enables SK012-COV |
| `--max-mock-ratio` | `3` | R09 fires when stubs + verifies exceed N times the assertions |

Paths may be files or folders. A file argument must end in `.kt`, `.kts`, `.java` or `.go`; anything else exits 2 and points to the lite script. Folders are walked in sorted order and only test files are read: names ending in `Test`, `Tests`, `Spec`, `IT` or `TestCase` with a Kotlin or Java extension, and `*_test.go`.

## Exit codes

| code | meaning |
|---|---|
| 0 | no findings at or over `--fail-on` |
| 1 | at least one finding at or over `--fail-on` |
| 2 | usage error, unreadable path, unsupported file, or a coverage file that is not JaCoCo XML |

## JSON

```json
{
  "files": [
    {"path": "src/test/MathTest.kt", "score": 75, "tests": 1, "findings": [
      {"rule": "SK012-R02", "severity": "error", "line": 4, "message": "assertion compares a value with itself: it can never fail"}
    ]}
  ],
  "summary": {"files": 1, "tests": 1, "errors": 1, "warnings": 0},
  "verdict": "reject"
}
```

- Files are sorted by path, findings by line, rule and message. Two runs on the same input give byte-identical output.
- `score` = 100 − 25 per error − 10 per warning, never below 0.
- `verdict` is `reject` with any error, `review` with warnings only, `approve` otherwise.

## Coverage

`--coverage` reads a JaCoCo XML report with a plain text scan (no XML parser, so the report's DOCTYPE is never fetched). A line counts as covered when `ci` > 0. Each source file with covered lines is matched by name to its test file (`Service.kt` to `ServiceTest.kt`); if that test file has tests without any assertion, SK012-COV is reported on the first one. JaCoCo does not record which test covered a line, so the finding says how many tests of the file assert nothing.

## Lite script

`sh skill/ai-test-reviewer/scripts/scan.sh <paths>` checks R01, R02 and R07 with POSIX sh and awk, also for `*.test.ts`, `*.spec.ts`, `*.test.js` and `*.spec.js`. Output lines are `file:line: rule severity message`, sorted; exit codes match the CLI.

## Related repositories

- sk011-go-test-craft: writing idiomatic Go tests (tables, fuzz, race).
- sk017: mutation testing, which measures what this tool only estimates.
- u031-eval-harness-mini and u083-repo-health: evaluation harness and repository health checks.

## Out of scope

Mutation testing, rewriting tests, running tests and measuring coverage.
