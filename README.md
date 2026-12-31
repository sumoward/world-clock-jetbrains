# Multi-Region Clock

A status-bar clock for JetBrains IDEs. Click the clock to open **Settings > Appearance > World Clock**.

Defaults: **Bangalore** (Asia/Kolkata), **Dublin** (Europe/Dublin), **New York** (America/New_York). **Add zone** starts with Toronto (America/Toronto). Configure zone order, custom labels, 12/24-hour format and optional seconds.

The status-bar clock follows the active IDE theme.

## Install / try

The plugin targets IntelliJ Platform build 243 (2024.3) and later. To try the current default branch, download the `world-clock-plugin` artifact from a successful [CI run on `master`](https://github.com/sumoward/world-clock-jetbrains/actions/workflows/ci.yml?branch=master) and extract the plugin ZIP, or run `./gradlew buildPlugin` with JDK 21 and use the ZIP in `build/distributions/`. Install the plugin ZIP via **Settings > Plugins > ⚙ > Install Plugin from Disk**.

See the [installation guide](docs/install.md) for details. For version `1.2.0`, use `world-clock-jetbrains-1.2.0.zip` from CI or a local build. The GitHub `v1.0.0` release ZIP does not include the [1.2.0 changes](CHANGELOG.md).

## Configure
See the [configuration guide](docs/configure.md) or the [wiki draft](docs/wiki/Configure.md).

## Publish
See the [Marketplace publishing guide](docs/publish.md). Nothing is published without Brian's approval.

## Support

If this plugin is useful to you, you can support its development via
[GitHub Sponsors](https://github.com/sponsors/sumoward) or
[Buy Me a Coffee](https://www.buymeacoffee.com/sumoward).

## Licence

World Clock family: [VS Code](https://github.com/sumoward/world-clock-vscode) · [JetBrains](https://github.com/sumoward/world-clock-jetbrains) · [Herdr](https://github.com/sumoward/world-clock-herdr) · [Chrome](https://github.com/sumoward/world-clock-chrome) · [Omarchy](https://github.com/sumoward/omarchy-world-clock).
