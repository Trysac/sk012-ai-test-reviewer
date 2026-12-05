# Project

`ai-test-reviewer` (`sk012`) reviews AI-generated tests before merging: empty assertions,
tautologies, asserting a stub's own return value, the class under test mocked away, swallowed
failures and coverage that no assertion backs. Kotlin, Java (JUnit, Kotest, MockK, Mockito) and Go.

Rules are identified as `SK012-Rnn`; [rules.md](rules.md) lists them and [usage.md](usage.md) shows
the command line. The lite skill in `skill/` covers R01, R02 and R07 without a build.
