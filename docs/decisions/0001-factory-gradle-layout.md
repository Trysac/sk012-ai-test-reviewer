# 0001. Adopt the factory Gradle layout for the quality gates

Status: accepted (2026-12-05)

## Context

The repository was built with `kotlinc` and a shell script. Central CI runs the factory gate
program, which expects the Gradle layout (`scripts/Check.java`, locked dependencies, ktlint, detekt,
Kover at 80 %).

## Decision

Adopt the factory gate program unchanged. Split the analyzer into smaller files and functions to
meet the detekt thresholds instead of suppressing findings. Wrap the existing fixture harness in a
JUnit test so coverage is measured. Keep `scripts/check.sh` as the legacy kotlinc gate.

## Consequences

- One gate command locally and in CI; no `@Suppress` or threshold changes.
- Contributors need a JDK 21.
