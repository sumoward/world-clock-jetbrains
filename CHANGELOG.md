# Changelog

## [Unreleased]

### Changed
- Renamed the plugin to Multi-Region Clock. The widget and settings page are still named World Clock.
- CI tests and builds the plugin, then uploads the ZIP as an Actions artifact instead of creating or overwriting the GitHub release ([#8](https://github.com/sumoward/world-clock-jetbrains/pull/8)).
- Bundled the Gradle wrapper JAR and made `gradlew` executable so the wrapper works from a fresh checkout (#8).

### Fixed
- Settings no longer silently drop invalid zones on apply: at least one zone is required, and an invalid ID is reported with its row number (#8).
- Active label and time-zone edits now count as changes and are committed when applying settings. Blank labels use defaults; changing a zone updates its default label without replacing a custom label (#8).
- Open widgets refresh immediately after settings are applied. Clock ticks now align to minute boundaries, or second boundaries when seconds are enabled (#8).

## [1.0.0] - 2026-12-24

### Added
- Configurable multi-zone world clock in the JetBrains status bar, released as World Clock. Click the widget to open its settings.
- Defaults: Bangalore (Asia/Kolkata), Dublin (Europe/Dublin),
  New York (America/New_York); **Add zone** starts with Toronto (America/Toronto).
- Settings > Appearance > World Clock: add/remove/reorder IANA zones,
  custom labels, 12/24-hour format, optional seconds.
- Status-bar text follows the active IDE theme.
