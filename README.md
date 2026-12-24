# World Clock for JetBrains

![Mock preview — labelled mockup, not a screenshot](../docs/images/jetbrains-mock.png)

Kotlin IntelliJ Platform plugin: status-bar widget, Settings > Appearance > World Clock.

Defaults: **Bangalore** (Asia/Kolkata), **Dublin** (Europe/Dublin), **New York** (America/New_York; Toronto America/Toronto one-click swap). Fully configurable: add/remove/reorder zones, custom labels, 12/24-hour, seconds, `theme: auto|light|dark`.

Financial Times look: salmon #fff1e5, ink, claret day / teal night, serif; proper dark variant.

## Install / try
JDK 21; `./gradlew buildPlugin test` (add wrapper once with `gradle wrapper`). Install zip via Settings > Plugins > Install Plugin from Disk.

## Configure
See [../docs/configure.md](../docs/configure.md) and [wiki](../wiki/Configure.md).

## Publish
JetBrains Marketplace vendor account, upload zip, moderation. Nothing published without Brian's approval.

## Licence
MIT — see [../LICENSE](../LICENSE). Part of [World Clock](../README.md).
