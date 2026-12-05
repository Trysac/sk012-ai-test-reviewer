# AGENTS.md

Instructions for coding agents (and humans) working on `ai-test-reviewer` (`sk012`).

## Commands

| Task | Command |
|---|---|
| Full quality gate | `java scripts/Check.java` |
| Format, compile tests, lint | `java scripts/Gradle.java --quiet spotlessApply testClasses detekt` |
| Tests only | `java scripts/Gradle.java --quiet test` |
| CLI jar | `kotlinc src/main/kotlin -include-runtime -d build/ai-test-reviewer.jar` |

The gate runs, in order: ktlint format check, kotlinc (warnings are errors) + detekt, semgrep,
tests with at least 80 % line coverage (Kover), the docs manifest, gitleaks and the dependency audit.
It needs a JDK 21; Gradle runs through `scripts/Gradle.java`.

## Layout

| Path | Contents |
|---|---|
| `src/main/kotlin/atr/` | The analyzer: `Main.kt` (CLI), `Source.kt` (masking, lines), `TestFinder.kt`, `Assertions.kt`, `CatchRules.kt`, `Sut.kt`, `Analyzer.kt` (rules), `Coverage.kt` (JaCoCo), `Render.kt`, `Model.kt`, `Patterns.kt`. |
| `src/test/kotlin/atr/tests/` | `Harness.kt` (fixture-driven checks) wrapped by the JUnit test `HarnessTest.kt`. |
| `testdata/` | Positive and negative fixtures per rule and language. |
| `skill/` | The agent skill, including the lite `scan.sh` script. |
| `scripts/` | Factory-owned gate scripts; do not edit (except the legacy `check.sh`). |

## Conventions

- Kotlin 2.x, JVM 21, standard library only at runtime.
- Never weaken a gate: no `@Suppress`, no threshold changes, no deleted tests.
- Split code to satisfy detekt (small classes and functions, `internal` for non-API code).
- Every rule change ships with positive and negative fixtures in `testdata/`.
- Conventional commits.
