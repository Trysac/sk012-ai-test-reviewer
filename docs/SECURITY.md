# Security model

`ai-test-reviewer` reads test files that may come from untrusted repositories or pull requests.

1. It only reads files; it never compiles, runs or imports them.
2. It makes no network calls and has no runtime dependencies beyond the Kotlin standard library.
3. Paths come from the command line; hidden folders and build/vendor folders are skipped.
4. Malformed input (bad JaCoCo XML, unknown flags) exits 2 with a message, never a stack trace.

Reporting: see [SECURITY.md](../SECURITY.md).
