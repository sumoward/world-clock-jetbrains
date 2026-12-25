# Publish

## CI builds

On pull requests and pushes to `main` or `master`, CI runs `gradle test buildPlugin` with Java 21 and Gradle 8.11.1 and uploads the ZIP as the `world-clock-plugin` Actions artifact. It does not create a GitHub release or replace release assets.

## JetBrains Marketplace

Publish only with Brian's approval. Use a JetBrains Marketplace vendor account and keep the publishing token and signing credentials in GitHub Actions secrets, not in the repository.

Pushing a tag matching `v*` triggers the separate Release workflow. It runs `gradle test verifyPlugin buildPlugin signPlugin publishPlugin` with the `PUBLISH_TOKEN`, `CERTIFICATE_CHAIN`, `PRIVATE_KEY`, and `PRIVATE_KEY_PASSWORD` secrets. The workflow publishes to JetBrains Marketplace, not GitHub Releases. Marketplace review applies after submission.
