# Stack

| Choice | Why |
|---|---|
| Kotlin 2.x on JVM 21 | Matches the tests it reviews; one toolchain. |
| Kotlin standard library only | No runtime dependencies to audit or update. |
| Gradle (via `scripts/Gradle.java`), locked dependencies | The factory gate layout for Kotlin. |
| ktlint (Spotless), detekt, semgrep | Format and lint gates. |
| JUnit 5 + Kover | Test runner and the 80 % coverage gate. |

Rejected: a Kotlin compiler-based parser (heavy dependency; regexes over masked source are enough
for these rules).
