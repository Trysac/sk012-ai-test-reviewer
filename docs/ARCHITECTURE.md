# Architecture

`ai-test-reviewer` is a single-process CLI. It never compiles or runs the tests it reviews.

1. `Main.kt` parses arguments (`parseArgs`, `usageProblem`) and walks the given paths for test files.
2. `Source.kt` loads a file, detects the language (Kotlin, Java, Go) and builds a masked copy where
   comments and string contents are blanked, so regexes never match inside them.
3. `TestFinder.kt` finds test functions (JUnit annotations, Kotest specs, Go `TestXxx`) and their bodies.
4. `Analyzer.kt` applies the rules per file and per test, using `AssertionReader` (`Assertions.kt`),
   `CatchRules` and `Sut` (the class under test, from the file name).
5. `Coverage.kt` optionally reads a JaCoCo XML report for coverage that no assertion backs.
6. `Render.kt` prints Markdown or JSON; output is sorted, so it is deterministic.

Exit codes: 0 clean (below `--fail-on`), 1 findings at or above `--fail-on`, 2 usage or input error.
