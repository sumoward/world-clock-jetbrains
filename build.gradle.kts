plugins {
    id("java")
    id("org.jetbrains.kotlin.jvm") version "2.1.0"
    id("org.jetbrains.intellij.platform") version "2.2.1"
}
group = "ie.sumoward"
version = "1.0.0"
repositories { mavenCentral(); intellijPlatform { defaultRepositories() } }
dependencies {
    intellijPlatform { intellijIdeaCommunity("2024.3") }
    testImplementation(kotlin("test"))
}
kotlin { jvmToolchain(21) }
intellijPlatform {
    pluginConfiguration {
        name = "World Clock"
        ideaVersion { sinceBuild = "243" }
    }
}
tasks.test { useJUnitPlatform() }
