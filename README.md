# sk012-ai-test-reviewer

Review AI-generated tests before merging: empty assertions, tautologies, asserting a stub's own return value, the class under test mocked away, swallowed failures and coverage that no assertion backs. Kotlin, Java (JUnit, Kotest, MockK, Mockito) and Go. Deterministic and offline: it parses the tests and never runs them.

## Install

```
kotlinc src/main/kotlin -include-runtime -d build/ai-test-reviewer.jar
java -jar build/ai-test-reviewer.jar --version
```

Needs `kotlinc` (Kotlin 2.x) and a JDK 21 on `PATH`; no runtime dependencies beyond the Kotlin standard library. The quality gate is `java scripts/Check.java` (see [AGENTS.md](AGENTS.md)).

Lite skill without building anything: copy `skill/ai-test-reviewer/` into your skills folder and run `sh scripts/scan.sh <path>` (R01, R02, R07, also for TypeScript and JavaScript).

## Usage

```
ai-test-reviewer scan src/test                        # Markdown report
ai-test-reviewer scan src/test --format json
ai-test-reviewer scan src/test --fail-on warn         # warnings also fail
ai-test-reviewer scan src/test --coverage build/reports/jacoco/test/jacocoTestReport.xml
ai-test-reviewer scan . --max-mock-ratio 4            # tune R09
```

`ai-test-reviewer` stands for `java -jar build/ai-test-reviewer.jar`. Folders are walked in sorted order; only test files are read (`*Test.kt`, `*Tests.java`, `*Spec.kt`, `*IT.java`, `*_test.go` and similar), and `build/`, `out/`, `target/`, `vendor/`, `node_modules/`, `testdata/` and hidden folders below each path are skipped.

Example:

```
Verdict: **reject** | files: 1 | tests: 2 | errors: 1 | warnings: 1

| file | line | rule | severity | message |
|---|---:|---|---|---|
| src/test/ServiceTest.kt | 5 | SK012-COV | warn | jacoco reports 2 covered lines in Service.kt, but 1 of 2 tests here assert nothing: part of that coverage is fake |
| src/test/ServiceTest.kt | 5 | SK012-R01 | error | test coversRun has no assertion: it passes whatever the code does |
```

## Rules

| id | severity | detects |
|---|---|---|
| SK012-R01 | error | test without any assertion, verify or expected exception |
| SK012-R02 | error | assertion comparing a value with itself |
| SK012-R03 | error | assertion on the value a stub was told to return |
| SK012-R04 | error | the class under test is mocked or spied |
| SK012-R05 | error | try/catch that swallows failures or lacks `fail()` |
| SK012-R06 | warn | only not-null checks |
| SK012-R07 | warn | skipped test without a reason |
| SK012-R08 | error | expected value computed by the code under test |
| SK012-R09 | warn | stubs and verifies outnumber assertions (default 3:1) |
| SK012-R10 | warn | non-descriptive test name |
| SK012-COV | warn | covered source whose tests include assertion-less ones |

Details in [docs/rules.md](docs/rules.md).

## Exit codes

0 no findings at or over `--fail-on` (default `error`), 1 findings, 2 usage or input error (bad flag, missing path, unsupported file, not a JaCoCo report).

## More

- [docs/usage.md](docs/usage.md) CLI reference, JSON schema, scoring, related repositories
- [docs/rules.md](docs/rules.md) rules with examples
- [docs/process-log.md](docs/process-log.md) how this was built
- [skill/](skill/ai-test-reviewer/) the free lite skill

MIT licensed. No network, no environment reads, analyzed code is never executed.
