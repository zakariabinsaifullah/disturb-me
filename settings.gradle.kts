pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        // Google's mirror of Maven Central, listed first: on some networks Maven Central answers 403 to Java clients.
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Google's mirror of Maven Central, listed first: on some networks Maven Central answers 403 to Java clients.
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
    }
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

rootProject.name = "DisturbMe"

include(":app")

// Shared building blocks
include(":core:common")
include(":core:model")
include(":core:designsystem")
include(":core:ui")
include(":core:i18n")
include(":core:database")
include(":core:datastore")
include(":core:data")
include(":core:testing")

// Screens (one module per bottom tab or flow)
include(":feature:onboarding")
include(":feature:home")
include(":feature:prayer")
include(":feature:rules")
include(":feature:insights")
include(":feature:settings")

// Background engines (no UI of their own, except the disturb overlays)
include(":engine:rules")
include(":engine:scheduler")
include(":engine:prayer")
include(":engine:monitor")
include(":engine:disturb")
include(":engine:strictness")
