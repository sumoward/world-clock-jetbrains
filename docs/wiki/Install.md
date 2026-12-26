# Install

Multi-Region Clock targets IntelliJ Platform build 243 (2024.3) or later.

1. From a successful [CI run on `master`](https://github.com/sumoward/world-clock-jetbrains/actions/workflows/ci.yml?branch=master), download the `world-clock-plugin` artifact and extract the plugin ZIP. Or build from the repository root with JDK 21: run `./gradlew buildPlugin` and find the ZIP in `build/distributions/`.
2. In the IDE, open **Settings > Plugins**, select the gear menu, and choose **Install Plugin from Disk**. Select the plugin ZIP and restart if prompted.
3. Click the **World Clock** widget in the status bar to configure it.

For version `1.1.0`, use `world-clock-jetbrains-1.1.0.zip` from CI or a local build. The GitHub `v1.0.0` release ZIP does not include the [1.1.0 changes](https://github.com/sumoward/world-clock-jetbrains/blob/master/CHANGELOG.md).
