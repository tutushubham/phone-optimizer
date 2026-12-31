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
        mavenCentral()
    }
}

rootProject.name = "phone-optimizer"
include(":app", ":advanced:clear-cache", ":feature:shortcuts", ":feature:memory", ":feature:battery", ":feature:cache-helper", ":feature:widget", ":feature:brightness", ":advanced:restricted-access", ":advanced:junk-scan", ":advanced:large-files")

// android-libs is built from source until its first release (docs/architecture.md 2.2).
// factoryLibs.path: absolute path of an android-libs clone, set in ~/.gradle/gradle.properties or with -P.
// The clone should be at factoryLibs.commit (gradle.properties); CI checks out exactly that commit.
val factoryLibs = providers.gradleProperty("factoryLibs.path").orNull
    ?: error(
        "Set factoryLibs.path to an android-libs clone (absolute path) in ~/.gradle/gradle.properties " +
            "or pass -PfactoryLibs.path=<path>. See docs/architecture.md 2.2.",
    )
check(file(factoryLibs).resolve("settings.gradle.kts").isFile) { "factoryLibs.path=$factoryLibs is not an android-libs clone" }
includeBuild(factoryLibs)

// Make drift visible: a local clone at another commit than the pin builds code CI will not see.
val pinned = providers.gradleProperty("factoryLibs.commit").orNull
val head =
    runCatching {
        providers.exec { commandLine("git", "-C", factoryLibs, "rev-parse", "HEAD") }.standardOutput.asText.get().trim()
    }.getOrNull()
if (pinned != null && head != null && head != pinned) {
    logger.warn("android-libs at $factoryLibs is at $head, not the pinned factoryLibs.commit $pinned")
}
