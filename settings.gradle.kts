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
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // GitHub-hosted runners can hit Maven Central's shared IP rate limit.
        if (System.getenv("GITHUB_ACTIONS") == "true") {
            maven("https://maven-central.storage-download.googleapis.com/maven2") {
                content { includeGroup("org.robolectric") }
            }
        }
        mavenCentral()
    }
}

rootProject.name = "Znaky"

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

include(":app")

include(":core:model")
include(":core:art")
include(":core:domain")
include(":core:database")
include(":core:data")
include(":core:designsystem")

include(":feature:home")
include(":feature:practice")
include(":feature:exam")
include(":feature:stats")
include(":feature:learn")
include(":feature:visual")
include(":feature:car")
