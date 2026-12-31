// F9 junk scan (docs/modules.md, PP). :app reaches it by fullImplementation alone, so play has neither the code nor the words.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    id("po.guards")
}

ktlint {
    version.set(libs.versions.ktlint.get())
    android.set(true)
}

android {
    namespace = "io.github.tutushubham.phoneoptimizer.advanced.junkscan"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig { minSdk = 33 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        // Sources in src/screenshotTest; reference images change only after the owner has seen the diff.
        @Suppress("UnstableApiUsage")
        screenshotTests.create("screenshotTest") {
            engineVersion =
                libs.versions.screenshot
                    .get()
            targetVariants.add("debug")
            dependencies {
                implementation(project.dependencies.platform(libs.androidx.compose.bom))
                implementation(libs.androidx.compose.ui.tooling)
                implementation(libs.screenshot.validation.api)
            }
        }
    }
}

tasks.matching { it.name == "check" }.configureEach { dependsOn("testDebugScreenshotTestDefaultTestSuite") }

dependencies {
    implementation(libs.factory.access)
    implementation(libs.factory.designsystem)
    implementation(libs.factory.device)
    implementation(libs.factory.disclosure)
    implementation(libs.factory.feature.api)
    implementation(libs.factory.safety)
    implementation(libs.factory.scan)
    implementation(project(":advanced:restricted-access"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.factory.testing)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
