pluginManagement {
    repositories {
        gradlePluginPortal()
        maven {
            name = "NeoForged"
            url = uri("https://maven.neoforged.net/releases")
        }
    }
    plugins {
        id("net.neoforged.moddev") version "2.0.150"
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "weave"

include(
    "weave-api",
    "weave-core",
    "weave-sandbox",
    "weave-neoforge",
    "weave-forge",
    "weave-tests",
    "weave-benchmarks",
)
