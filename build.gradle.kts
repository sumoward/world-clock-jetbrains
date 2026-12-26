plugins {
    id("java")
    id("org.jetbrains.kotlin.jvm") version "2.1.0"
    id("org.jetbrains.intellij.platform") version "2.2.1"
}

group = "ie.sumoward"
version = "1.1.0"

val targetIdeVersion = "2024.3"

repositories {
    mavenCentral()
    intellijPlatform { defaultRepositories() }
}

dependencies {
    intellijPlatform {
        intellijIdeaCommunity(targetIdeVersion)
        pluginVerifier("1.398")
    }
    testImplementation(kotlin("test"))
}

kotlin { jvmToolchain(21) }

intellijPlatform {
    pluginConfiguration {
        // Marketplace limit: name <= 30 characters.
        name = "Multi-Region Clock"
        version = project.version.toString()
        ideaVersion {
            sinceBuild = "243"
            untilBuild = provider { null }
        }
        changeNotes = """
            <h3>${project.version}</h3>
            <ul>
              <li>Settings save edits in progress, require at least one zone, and identify invalid time zones by row instead of dropping them.</li>
              <li>Blank labels use defaults, and changing a time zone updates its default label without replacing a custom label. Row controls reflect which moves and removals are available.</li>
              <li>Open clocks refresh as soon as settings are applied, and ticks align to minute or second boundaries.</li>
              <li>The status bar tooltip shows each zone and the configuration hint on separate lines, with special characters in labels displayed literally.</li>
              <li>Updated install, configuration, and publishing guides for Multi-Region Clock. The repository includes a working Gradle wrapper, and CI uploads the ZIP as an artifact without modifying GitHub releases.</li>
            </ul>
        """.trimIndent()
    }
    // Signing secrets come from environment / GitHub Actions secrets only.
    // Never commit certificate, key, or password values.
    signing {
        certificateChain = providers.environmentVariable("CERTIFICATE_CHAIN")
        privateKey = providers.environmentVariable("PRIVATE_KEY")
        password = providers.environmentVariable("PRIVATE_KEY_PASSWORD")
    }
    publishing {
        token = providers.environmentVariable("PUBLISH_TOKEN")
    }
    pluginVerification {
        ides {
            ide("IC", targetIdeVersion)
        }
    }
}

tasks.test { useJUnitPlatform() }
