# Changelog

All notable changes to this project are documented here. The format follows Keep a Changelog.

## [Unreleased]

### Changed

- Build and gates moved to the factory Gradle layout (`java scripts/Check.java`) for central CI.
- Analyzer split into smaller files (`TestFinder`, `Assertions`, `CatchRules`, `Sut`, `Patterns`)
  to pass detekt; behavior is unchanged.

## [0.1.0]

- First release: rules SK012-R01 to R10, Markdown and JSON output, JaCoCo coverage check, lite skill.
