// All-files access (docs/modules.md, PP). The only module that declares MANAGE_EXTERNAL_STORAGE; :app reaches it
// by fullImplementation alone, so the play build holds neither the permission nor its strings.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ktlint)
    id("po.guards")
}

ktlint {
    version.set(libs.versions.ktlint.get())
    android.set(true)
}

android {
    namespace = "io.github.tutushubham.phoneoptimizer.advanced.restrictedaccess"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig { minSdk = 33 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions { unitTests.isIncludeAndroidResources = true }
}

dependencies {
    api(libs.factory.access)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
