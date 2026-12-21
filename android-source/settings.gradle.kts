pluginManagement {
    repositories {
        // Resolve plugin markers and plugin artifacts through the Gradle Plugin Portal first.
        // This avoids Maven Central throttling (HTTP 429) for Kotlin Gradle plugin artifacts.
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "YekiVPN"
include(":app")
