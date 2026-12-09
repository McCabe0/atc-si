pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    // Repositories are declared once, here. A module declaring its own fails the build.
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
    }
}

rootProject.name = "airspace"

// Add modules only when a ticket needs them (ADR-022).
include(":modules:simulation-clock")
include(":modules:aircraft-domain")
include(":modules:scenario-engine")
include(":apps:simulation-service")
