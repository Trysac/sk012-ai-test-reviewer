# Contributing

Thanks for helping improve `ai-test-reviewer`.

1. Open an issue describing the false positive, false negative or new rule.
2. Add fixtures under `testdata/` (positive and negative) and a harness check.
3. Run `java scripts/Check.java`; it must pass without changing any gate.
4. Use conventional commits (`feat:`, `fix:`, `docs:`, `ci:`).
