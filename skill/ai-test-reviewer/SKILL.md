---
name: ai-test-reviewer
description: "Review AI-generated tests for empty assertions, tautologies, tests that only verify mocks and fake coverage. Use when auditing JUnit, Kotest, MockK, Mockito or Go tests before merging."
metadata:
  version: "1.0.0"
---

# AI Test Reviewer

Find tests that pass whatever the code does: no assertion, a value compared with itself, a stub checked against its own return value, the class under test mocked away.

## When to use

- "Review the tests the assistant just wrote."
- "Are these tests real or just coverage?"
- Before merging a change whose tests were generated, in Kotlin, Java, Go, TypeScript or JavaScript.

## When NOT to use

- Writing new tests from scratch: use go-test-craft for Go, or characterization-tests to pin legacy Java behaviour.
- Kotest specs: the script does not read them; review those by hand with the rules table.
- Measuring whether tests catch real bugs: run mutation testing with property-mutation-testing; this review reads test code only.
- Intermittent failures and flaky suites: use flaky-test-triage.
- Reviewing the production code under test: this skill looks at assertions and mocks, not at the logic they exercise.

## Flow

1. List the test files of the change (`*Test.kt`, `*Test.java`, `*_test.go`, `*.test.ts`, `*.spec.js` and similar).
2. Run `sh scripts/scan.sh <paths>` for R01, R02 and R07.
3. Read each test against the checklist in `references/checklist.md` for the rules the script cannot see (R03 to R06, R08 to R10).
4. Confirm every finding against the code under test: a test may assert through a helper the script does not know.
5. For each confirmed finding, propose one real assertion on the behavior, or delete the test if it checks nothing worth keeping.
6. If a JaCoCo or Go cover report exists, mark coverage that only assertion-less tests produce as fake.
7. Rerun the script and report the verdict.

## Rules

| id | severity | rule |
|---|---|---|
| SK012-R01 | error | Every test asserts something (an assert, expect, verify, `t.Error`, or an expected exception). |
| SK012-R02 | error | No assertion compares a value with itself (`assertEquals(5, 5)`, `assertTrue(true)`). |
| SK012-R03 | error | Never assert the value a stub was told to return. |
| SK012-R04 | error | Never mock or spy the class under test. |
| SK012-R05 | error | No try/catch that swallows assertion failures; use `assertThrows`. |
| SK012-R06 | warn | A not-null check alone is not an assertion on behavior. |
| SK012-R07 | warn | A skipped test states why. |
| SK012-R08 | error | The expected value is not computed by the code under test. |
| SK012-R09 | warn | Stubs and verifies do not outnumber real assertions three to one. |
| SK012-R10 | warn | Test names describe the behavior (`test1`, `works` do not). |

## Scripts

`sh scripts/scan.sh <path> [path...]` checks R01, R02 and R07 with plain sh and awk. It skips `build/`, `out/`, `target/`, `vendor/`, `node_modules/`, `testdata/` and hidden folders below each path.

```
$ sh scripts/scan.sh src/test
src/test/kotlin/ServiceTest.kt:5: SK012-R01 error test runsTheJob has no assertion: it passes whatever the code does
src/test/kotlin/MathTest.kt:4: SK012-R02 error assertion compares a value with itself: it can never fail
```

Exit codes: 0 no findings, 1 findings, 2 usage error or unreadable path. Output is sorted and identical across runs.

## Report format

```
## Test review: <change>
Verdict: approve | review | reject
- SK012-R01 ServiceTest.kt:5 runsTheJob: add assertEquals(Status.DONE, sut.run())
- Deleted: <tests with nothing worth asserting>
- Coverage: <real | partly fake | not measured>
```

Verdict: reject on any error, review on warnings only, approve when clean.

## Limits

- The script is line based and expects one test function per block with balanced braces; it does not read Kotest specs.
- A custom assertion helper with an unusual name counts as no assertion: confirm before reporting.
- It never runs the tests, never measures coverage and never rewrites tests by itself.
