# Install

Multi-Region Clock targets JetBrains IDEs based on IntelliJ Platform build 243 (2024.3) or later. It is built against IntelliJ IDEA Community 2024.3.

## Get a plugin ZIP

- **GitHub Actions:** Open a successful [CI run on `master`](https://github.com/sumoward/world-clock-jetbrains/actions/workflows/ci.yml?branch=master), download the `world-clock-plugin` artifact, and extract the plugin ZIP from it. CI runs `gradle test buildPlugin` and uploads the artifact; it does not create or update GitHub releases.
- **Local build:** With JDK 21, run `./gradlew buildPlugin` from the repository root. The plugin ZIP is in `build/distributions/`. To run tests as well, use `./gradlew test buildPlugin`.

For version `1.1.0`, use `world-clock-jetbrains-1.1.0.zip` from CI or a local build. The GitHub `v1.0.0` release ZIP does not include the [1.1.0 changes](../CHANGELOG.md).

## Install in the IDE

Open **Settings > Plugins**, select the gear menu, choose **Install Plugin from Disk**, and select the plugin ZIP. Restart if prompted. Click **World Clock** in the status bar to [configure it](configure.md).
