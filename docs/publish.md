# Publish

## CI builds

On pull requests and pushes to `main` or `master`, CI runs `gradle test verifyPlugin buildPlugin` with Java 21 and Gradle 8.11.1 and uploads the ZIP as the `world-clock-plugin` Actions artifact. It does not create a GitHub release or replace release assets.

## JetBrains Marketplace

Publish only with Brian's approval. Use a JetBrains Marketplace vendor account and keep the publishing token and signing credentials in GitHub Actions secrets, not in the repository.

Pushing a tag matching `v*` runs the separate Release workflow, which tests, verifies and builds the plugin and uploads the ZIP as an artifact. It does not publish. To publish, run the workflow by hand from the version tag with **publish** ticked. Both need the tag to match the version in `build.gradle.kts`. Tags on commits from before this change still publish on push, so do not add tags to older commits.

Publishing uses the `PUBLISH_TOKEN`, `CERTIFICATE_CHAIN`, `PRIVATE_KEY`, and `PRIVATE_KEY_PASSWORD` secrets and goes to JetBrains Marketplace, not GitHub Releases. Marketplace review applies after submission.
