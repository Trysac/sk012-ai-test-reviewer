# Testing

- `java scripts/Check.java` runs the tests with Kover and fails below 80 % line coverage.
- `src/test/kotlin/atr/tests/Harness.kt` drives the CLI over `testdata/`: every rule has a positive
  fixture that must raise it and a negative fixture that must stay clean; it also checks the spec's
  minimum cases, parsing details, exit codes and output determinism.
- `HarnessTest.kt` runs the harness under JUnit 5 and fails with the list of failed checks.
- `sh scripts/check.sh` is the legacy kotlinc-only gate; it also checks the lite skill script.
