plugins {
    id("java")
    id("org.jetbrains.kotlin.jvm") version "2.1.0"
    id("org.jetbrains.intellij.platform") version "2.2.1"
}

group = "ie.sumoward"
version = "1.0.0"

repositories {
    mavenCentral()
    intellijPlatform { defaultRepositories() }
}

dependencies {
    intellijPlatform {
        intellijIdeaCommunity("2024.3")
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
            <h3>1.0.0</h3>
            <ul>
              <li>First release: configurable multi-zone world clock in the status bar.</li>
              <li>Defaults Bangalore, Dublin, New York; Toronto one click away.</li>
              <li>Add/remove/reorder zones, custom labels, 12/24-hour, optional seconds.</li>
              <li>Financial Times light styling and dark mode (auto/light/dark).</li>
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
            recommended()
        }
    }
}

tasks.test { useJUnitPlatform() }
