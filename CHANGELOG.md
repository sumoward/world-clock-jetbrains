# Changelog

## [1.2.0] - 2026-12-27

### Added
- Per-region national default colours in the status bar (`CustomStatusBarWidget`) with bundled IANA country mapping and Financial Times claret/teal fallback for non-national zones ([#13](https://github.com/sumoward/world-clock-jetbrains/pull/13)).
- Per-region colour overrides with colour swatch preview, picker, and reset-to-Auto in Settings > Appearance > World Clock, automatically adapted for Light and Dark IDE theme contrast (#13).

## [1.1.0] - 2026-12-26

### Changed
- Updated the repository for the published plugin name, Multi-Region Clock. The widget and settings page are still named World Clock.
- CI tests and builds the plugin, then uploads the ZIP as an Actions artifact instead of creating or overwriting the GitHub release ([#8](https://github.com/sumoward/world-clock-jetbrains/pull/8)).
- Bundled the Gradle wrapper JAR and made `gradlew` executable so the wrapper works from a fresh checkout (#8).
- Configured binary compatibility verification against the IntelliJ IDEA Community 2024.3 build target.
- Updated the README, contributor guide, and documentation and wiki drafts for installation, configuration, and publishing ([#9](https://github.com/sumoward/world-clock-jetbrains/pull/9)).

### Fixed
- Settings no longer silently drop invalid zones on apply: at least one zone is required, and an invalid ID is reported with its row number (#8).
- Active label and time-zone edits now count as changes and are committed when applying settings. Blank labels use defaults; changing a zone updates its default label without replacing a custom label (#8).
- The Remove, Move up, and Move down buttons are enabled only when their actions are available for the selected row (#8).
- Open widgets refresh immediately after settings are applied. Clock ticks now align to minute boundaries, or second boundaries when seconds are enabled (#8).
- The status bar tooltip shows each zone and the configuration hint on its own line, and renders special characters in custom labels literally ([#10](https://github.com/sumoward/world-clock-jetbrains/pull/10)).

## [1.0.0] - 2026-12-24

### Added
- Configurable multi-zone world clock in the JetBrains status bar. The GitHub release is titled World Clock; its ZIP and the Marketplace listing use Multi-Region Clock. Click the widget to open its settings.
- Defaults: Bangalore (Asia/Kolkata), Dublin (Europe/Dublin),
  New York (America/New_York); **Add zone** starts with Toronto (America/Toronto).
- Settings > Appearance > World Clock: add/remove/reorder IANA zones,
  custom labels, 12/24-hour format, optional seconds.
- Status-bar text follows the active IDE theme.
