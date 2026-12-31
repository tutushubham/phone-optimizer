import com.android.build.api.artifact.SingleArtifact
import guards.ClasspathGuard
import guards.CopyGuard
import guards.DependencyResources
import guards.DistributionPolicy
import guards.ManifestGuard
import guards.ReleaseContactGate
import guards.SideloadSigning

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    id("po.guards")
}

// One policy file drives every distribution guard and the D5 registry gate (docs/architecture.md 5.3, 8).
val policyFile = rootProject.layout.projectDirectory.file("distribution-policy")
val distributionPolicy = DistributionPolicy.parse(providers.fileContents(policyFile).asText.get())

// X5: every task that produces a release artifact depends on this; debug builds do not.
val releaseContactGate =
    tasks.register<ReleaseContactGate>("releaseContactGate") {
        contact.set(
            providers.fileContents(layout.projectDirectory.file("src/main/res/values/strings.xml")).asText.map {
                ReleaseContactGate.stringResource(it, "about_contact_placeholder")
            },
        )
    }

// The owner's keystore, read from outside the repo (README, "Sideload signing"). Null when nothing is set.
val sideloadSigning =
    SideloadSigning.resolve(rootDir) { property, variable ->
        providers.gradleProperty(property).orElse(providers.environmentVariable(variable)).orNull
    }

ktlint {
    version.set(libs.versions.ktlint.get())
    android.set(true)
}

android {
    namespace = "io.github.tutushubham.phoneoptimizer"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "io.github.tutushubham.phoneoptimizer"
        minSdk = 33
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    val sideload =
        sideloadSigning?.let { signing ->
            signingConfigs.create("sideload") {
                storeFile = signing.storeFile
                storePassword = signing.storePassword
                keyAlias = signing.keyAlias
                keyPassword = signing.keyPassword
            }
        }

    // full: personal sideload build, offline. play: the Play-safe subset (docs/architecture.md, flavors).
    flavorDimensions += "distribution"
    productFlavors {
        listOf("full", "play").forEach { flavor ->
            create(flavor) {
                dimension = "distribution"
                // Sideload signs fullRelease only: debug's own signing config wins over a flavor's.
                if (flavor == "full") signingConfig = sideload
                val classes = distributionPolicy.list("$flavor.allowedClass").joinToString(",")
                buildConfigField("String", "ALLOWED_DISTRIBUTION_CLASSES", "\"$classes\"")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        // Home layout shots; reference images change only after the owner has seen the diff.
        @Suppress("UnstableApiUsage")
        screenshotTests.create("screenshotTest") {
            engineVersion =
                libs.versions.screenshot
                    .get()
            targetVariants.add("fullDebug")
            dependencies {
                implementation(project.dependencies.platform(libs.androidx.compose.bom))
                implementation(libs.androidx.compose.ui.tooling)
                implementation(libs.screenshot.validation.api)
            }
        }
    }
}

tasks.matching { it.name == "check" }.configureEach { dependsOn("testFullDebugScreenshotTestDefaultTestSuite") }

dependencies {
    implementation(libs.factory.designsystem)
    implementation(libs.factory.disclosure)
    implementation(libs.factory.device)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.factory.feature.api)
    implementation(libs.factory.settings)
    implementation(libs.factory.access)
    implementation(libs.factory.safety)
    implementation(libs.factory.scan)
    implementation(project(":feature:shortcuts"))
    implementation(project(":feature:memory"))
    implementation(project(":feature:battery"))
    // F4: full asks Android to clear (advanced:clear-cache); play keeps the guided walk.
    "playImplementation"(project(":feature:cache-helper"))
    implementation(project(":feature:widget"))
    // O3: "fullImplementation" here drops F5 and WRITE_SETTINGS from play.
    implementation(project(":feature:brightness"))
    "fullImplementation"(project(":advanced:restricted-access"))
    "fullImplementation"(project(":advanced:clear-cache"))
    "fullImplementation"(project(":advanced:junk-scan"))
    "fullImplementation"(project(":advanced:large-files"))
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.factory.testing)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.hilt.android.testing)
    testImplementation(libs.androidx.lifecycle.viewmodel.compose)
    kspTest(libs.hilt.compiler)
}

// Per-variant guards, each tested on a deliberate violation in build-logic (GuardFixtureTest).
androidComponents {
    onVariants { variant ->
        val flavorName = variant.productFlavors.single().second
        val suffix = variant.name.replaceFirstChar { it.uppercase() }
        val guards =
            mutableListOf<TaskProvider<*>>(
                // X8 (full), D3, X8, AD6 (play)
                tasks.register<ManifestGuard>("manifestGuard$suffix") {
                    flavor.set(flavorName)
                    policy.set(policyFile)
                    manifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
                },
                // D2, D3, AD6
                tasks.register<ClasspathGuard>("classpathGuard$suffix") {
                    flavor.set(flavorName)
                    policy.set(policyFile)
                    listOf(variant.runtimeConfiguration, variant.compileConfiguration).forEach { configuration ->
                        components.addAll(
                            configuration.incoming.resolutionResult.rootComponent
                                .map(ClasspathGuard::collect),
                        )
                    }
                },
            )
        if (flavorName == "play") {
            // D4: the app's own resources and every dependency's (android-res artifacts).
            guards +=
                tasks.register<CopyGuard>("removedFeatureGuard$suffix") {
                    policy.set(policyFile)
                    key.set("play.removedFeatureWord")
                    variant.sources.res
                        ?.all
                        ?.let { resources.from(it) }
                    dependencyResources.from(DependencyResources.of(variant.runtimeConfiguration))
                    requireDependencyResources.set(true)
                }
        }
        tasks.named("check") { dependsOn(guards) }
        if (variant.buildType == "release") {
            val producers = setOf("assemble$suffix", "bundle$suffix", "package$suffix", "package${suffix}Bundle")
            tasks.matching { it.name in producers }.configureEach { dependsOn(releaseContactGate) }
        }
    }
}
