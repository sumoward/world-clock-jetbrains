# Publish

## CI builds

CI runs `gradle test verifyPlugin buildPlugin` on pull requests and pushes to `main` or `master`. It uploads the ZIP as the `world-clock-plugin` Actions artifact without creating a GitHub release or replacing release assets.

## JetBrains Marketplace

Publish only with Brian's approval. Pushing a tag matching `v*` runs the separate Release workflow, which tests, verifies and builds the plugin and uploads the ZIP as an artifact. It does not publish. To publish, run the workflow by hand from the version tag with **publish** ticked. Both need the tag to match the version in `build.gradle.kts`. Tags on commits from before this change still publish on push, so do not add tags to older commits. The workflow uses Java 21, Gradle 8.11.1, and the `PUBLISH_TOKEN`, `CERTIFICATE_CHAIN`, `PRIVATE_KEY`, and `PRIVATE_KEY_PASSWORD` GitHub Actions secrets. A JetBrains Marketplace vendor account is required, and Marketplace review applies after submission.
