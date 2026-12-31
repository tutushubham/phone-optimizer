// F3: the home-screen widget (docs/modules.md). Not a FeatureEntry: it has no screen of its own.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ktlint)
    id("po.guards")
}

ktlint {
    version.set(libs.versions.ktlint.get())
    android.set(true)
}

android {
    namespace = "io.github.tutushubham.phoneoptimizer.feature.widget"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig { minSdk = 33 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    testOptions { unitTests.isIncludeAndroidResources = true }
}

dependencies {
    // Both appear in the public API (WidgetButton, openWidgetLink).
    api(libs.factory.device)
    api(libs.factory.widgetkit)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.glance.appwidget.testing)
}
