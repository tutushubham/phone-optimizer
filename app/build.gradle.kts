import com.android.build.api.artifact.SingleArtifact

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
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
        minSdk = 31
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    // full: personal sideload build, offline. play: the Play-safe subset (docs/architecture.md, flavors).
    flavorDimensions += "distribution"
    productFlavors {
        create("full") { dimension = "distribution" }
        create("play") { dimension = "distribution" }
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
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation(libs.factory.designsystem)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.factory.feature.api)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.hilt.android.testing)
    kspTest(libs.hilt.compiler)
}

// X8: the full build is offline. Its merged manifest may not hold INTERNET or AD_ID.
// The play allow-list widens only when the ads adapter lands (docs/architecture.md, ads seam).
val forbiddenPermissions =
    mapOf(
        "full" to listOf("android.permission.INTERNET", "com.google.android.gms.permission.AD_ID"),
        "play" to listOf("android.permission.INTERNET", "com.google.android.gms.permission.AD_ID"),
    )

abstract class CheckMergedManifest : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifest: RegularFileProperty

    @get:Input
    abstract val forbidden: ListProperty<String>

    @get:OutputFile
    abstract val report: RegularFileProperty

    @TaskAction
    fun check() {
        val text = manifest.get().asFile.readText()
        val found =
            forbidden.get().filter { permission ->
                Regex("""android:name\s*=\s*"${Regex.escape(permission)}"""").containsMatchIn(text)
            }
        if (found.isNotEmpty()) {
            throw GradleException("${manifest.get().asFile} declares forbidden permissions: ${found.joinToString()}")
        }
        report.get().asFile.writeText("ok\n")
    }
}

androidComponents {
    onVariants { variant ->
        val flavor = variant.productFlavors.single().second
        val task =
            tasks.register<CheckMergedManifest>("guard${variant.name.replaceFirstChar { it.uppercase() }}Permissions") {
                manifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
                forbidden.set(forbiddenPermissions.getValue(flavor))
                report.set(layout.buildDirectory.file("reports/manifest-check/${variant.name}.txt"))
            }
        tasks.named("check") { dependsOn(task) }
    }
}
