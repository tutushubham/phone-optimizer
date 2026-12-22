package guards

import org.gradle.testkit.runner.GradleRunner
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Each guard runs in a throwaway project against the real distribution-policy, once passing and once violating. */
class GuardFixtureTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val policy = File(System.getProperty("distributionPolicy")).readText()

    private fun runner(task: String, files: Map<String, String>, policyText: String = policy): GradleRunner {
        files.forEach { (path, text) -> folder.root.resolve(path).apply { parentFile.mkdirs() }.writeText(text) }
        folder.root.resolve("distribution-policy").writeText(policyText)
        val include = if (files.keys.any { it.startsWith("lib/") }) "\ninclude(\":lib\")" else ""
        folder.root.resolve("settings.gradle.kts").writeText("rootProject.name = \"fixture\"$include")
        folder.root.resolve("build.gradle.kts").writeText("plugins { id(\"po.guards\") }\n$task")
        return GradleRunner.create().withProjectDir(folder.root).withPluginClasspath().withArguments("guard", "-q")
    }

    private fun manifest(flavor: String, body: String, policyText: String = policy) =
        runner(
            """
            tasks.register<guards.ManifestGuard>("guard") {
                flavor.set("$flavor")
                policy.set(file("distribution-policy"))
                manifest.set(file("AndroidManifest.xml"))
            }
            """.trimIndent(),
            mapOf("AndroidManifest.xml" to "<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\">$body</manifest>"),
            policyText,
        )

    private fun permission(name: String) = "<uses-permission android:name=\"$name\" />"

    private fun classpath(flavor: String, vararg components: String) =
        runner(
            """
            tasks.register<guards.ClasspathGuard>("guard") {
                flavor.set("$flavor")
                policy.set(file("distribution-policy"))
                components.set(setOf(${components.joinToString { "\"$it\"" }}))
            }
            """.trimIndent(),
            emptyMap(),
        )

    private fun copy(key: String, text: String?) =
        runner(
            """
            tasks.register<guards.CopyGuard>("guard") {
                policy.set(file("distribution-policy"))
                key.set("$key")
                resources.from("res")
            }
            """.trimIndent(),
            if (text == null) emptyMap() else mapOf("res/values/strings.xml" to "<resources><string name=\"title\">$text</string></resources>"),
        )

    // X5: the value is read from strings.xml the way the app build reads it.
    private fun contact(value: String?) =
        runner(
            """
            tasks.register<guards.ReleaseContactGate>("guard") {
                contact.set(
                    providers.fileContents(layout.projectDirectory.file("strings.xml")).asText.map {
                        guards.ReleaseContactGate.stringResource(it, "contact")
                    },
                )
            }
            """.trimIndent(),
            mapOf("strings.xml" to "<resources>${value?.let { "<string name=\"contact\">$it</string>" }.orEmpty()}</resources>"),
        )

    @Test
    fun releaseContactFailsOnThePlaceholderAndPassesOnAnAddress() {
        assertFails(contact("NOT SET: the owner supplies this before release"), "not an address")
        // The same project and task again: the value is an input, so the earlier result is not reused.
        contact("someone@example.org").build()
        assertFails(contact("NOT SET: the owner supplies this before release"), "not an address")
    }

    @Test
    fun releaseContactFailsWhenMissing() = assertFails(contact(null), "not an address")

    private fun assertFails(runner: GradleRunner, expected: String) {
        val output = runner.buildAndFail().output
        assertTrue(output, output.contains(expected))
    }

    // X8: full is offline.
    @Test
    fun fullManifestPassesWithoutNetwork() {
        manifest("full", permission("android.permission.WRITE_SETTINGS") + permission("android.permission.QUERY_ALL_PACKAGES")).build()
    }

    @Test
    fun fullManifestFailsOnInternet() = assertFails(manifest("full", permission("android.permission.INTERNET")), "INTERNET")

    @Test
    fun fullManifestFailsOnAdId() =
        assertFails(manifest("full", permission("com.google.android.gms.permission.AD_ID")), "permission com.google.android.gms.permission.AD_ID")

    // D3: play has no restricted permission, Shizuku or accessibility service.
    @Test
    fun playManifestPassesWithPlaySafePermission() {
        manifest("play", permission("android.permission.WRITE_SETTINGS")).build()
    }

    @Test
    fun playManifestFailsOnBannedPermission() =
        assertFails(manifest("play", permission("android.permission.QUERY_ALL_PACKAGES")), "QUERY_ALL_PACKAGES")

    @Test
    fun playManifestFailsOnPrefixedPermission() =
        assertFails(manifest("play", permission("android.permission.READ_MEDIA_IMAGES")), "READ_MEDIA_IMAGES")

    @Test
    fun playManifestFailsOnShizukuProvider() =
        assertFails(
            manifest("play", "<application><provider android:name=\"rikka.shizuku.ShizukuProvider\" /></application>"),
            "provider rikka.shizuku.ShizukuProvider",
        )

    @Test
    fun playManifestFailsOnAccessibilityService() =
        assertFails(
            manifest(
                "play",
                "<application><service android:name=\".Auto\" android:permission=\"android.permission.BIND_ACCESSIBILITY_SERVICE\" /></application>",
            ),
            "guarded by android.permission.BIND_ACCESSIBILITY_SERVICE",
        )

    @Test
    fun manifestFailsClosedWithoutPolicyKey() =
        assertFails(manifest("play", permission("android.permission.WRITE_SETTINGS"), policyText = "# empty\n"), "no values for 'play.bannedPermission'")

    // D3, D2: play's classpath has no advanced module or Shizuku; full has no ads.
    @Test
    fun playClasspathPassesWithSharedModules() {
        classpath("play", ":designsystem", "androidx.core:core").build()
    }

    @Test
    fun playClasspathFailsOnAdvancedModule() = assertFails(classpath("play", ":designsystem", ":advanced:elevated"), ":advanced:elevated")

    @Test
    fun playClasspathFailsOnShizuku() = assertFails(classpath("play", "dev.rikka.shizuku:api"), "dev.rikka.shizuku:api")

    @Test
    fun fullClasspathPassesWithAdvancedModule() {
        classpath("full", ":advanced:elevated", "dev.rikka.shizuku:api").build()
    }

    @Test
    fun fullClasspathFailsOnAds() = assertFails(classpath("full", ":ads-admob"), ":ads-admob")

    // X9: honest copy.
    @Test
    fun copyPassesOnMeasuredWording() {
        copy("copy.banned", "Battery at 80%").build()
    }

    @Test
    fun copyFailsOnBoosterWording() = assertFails(copy("copy.banned", "Boost your phone"), "\\bboost")

    @Test
    fun copyFailsClosedWithoutResources() = assertFails(copy("copy.banned", null), "no string resources to check")

    // D4: play never mentions removed features.
    @Test
    fun removedFeatureWordsPassOnPlaySafeCopy() {
        copy("play.removedFeatureWord", "Pick photos to review").build()
    }

    @Test
    fun removedFeatureWordsFailOnShizuku() = assertFails(copy("play.removedFeatureWord", "Grant Shizuku access"), "shizuku")

    @Test
    fun manifestFailsClosedWithoutComponentKey() =
        assertFails(
            manifest("play", permission("android.permission.WRITE_SETTINGS"), policyText = "play.bannedPermission: x\n"),
            "no values for 'play.bannedComponent'",
        )

    @Test
    fun classpathFailsClosedWhenEmpty() = assertFails(classpath("play"), "no dependencies found")

    // D4 through a dependency: the app's own clean resources must not hide a dependency's banned copy.
    private fun withDependency(libArtifact: String, libFiles: Map<String, String>) =
        runner(
            """
            val deps by configurations.creating {
                isCanBeConsumed = false
                attributes { attribute(Attribute.of("fixture", String::class.java), "res") }
            }
            dependencies { deps(project(":lib")) }
            tasks.register<guards.CopyGuard>("guard") {
                policy.set(file("distribution-policy"))
                key.set("play.removedFeatureWord")
                resources.from("res")
                dependencyResources.from(guards.DependencyResources.of(deps))
                requireDependencyResources.set(true)
            }
            """.trimIndent(),
            libFiles +
                mapOf(
                    "res/values/strings.xml" to "<resources><string name=\"app\">Pick photos</string></resources>",
                    "lib/build.gradle.kts" to
                        """
                        val res by configurations.creating {
                            isCanBeResolved = false
                            attributes { attribute(Attribute.of("fixture", String::class.java), "res") }
                        }
                        artifacts { add("res", file("$libArtifact")) { type = if ("$libArtifact" == "res") "android-res" else "jar" } }
                        """.trimIndent(),
                ),
        )

    @Test
    fun removedFeatureWordsPassOnCleanDependency() {
        withDependency("res", mapOf("lib/res/values/strings.xml" to "<resources><string name=\"lib\">Battery</string></resources>")).build()
    }

    @Test
    fun removedFeatureWordsFailInDependency() =
        assertFails(
            withDependency("res", mapOf("lib/res/values/strings.xml" to "<resources><string name=\"lib\">Use Shizuku</string></resources>")),
            "shizuku",
        )

    @Test
    fun removedFeatureWordsFailClosedWithoutDependencyResources() =
        assertFails(withDependency("lib.jar", mapOf("lib/lib.jar" to "x")), "no dependency string resources")
}
