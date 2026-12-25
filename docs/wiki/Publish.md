# Publish

## CI builds

CI runs `gradle test buildPlugin` on pull requests and pushes to `main` or `master`. It uploads the ZIP as the `world-clock-plugin` Actions artifact without creating a GitHub release or replacing release assets.

## JetBrains Marketplace

Publish only with Brian's approval. Pushing a tag matching `v*` triggers the separate Release workflow, which tests, verifies, builds, signs, and publishes the plugin to JetBrains Marketplace. It uses Java 21, Gradle 8.11.1, and the `PUBLISH_TOKEN`, `CERTIFICATE_CHAIN`, `PRIVATE_KEY`, and `PRIVATE_KEY_PASSWORD` GitHub Actions secrets. A JetBrains Marketplace vendor account is required, and Marketplace review applies after submission.
