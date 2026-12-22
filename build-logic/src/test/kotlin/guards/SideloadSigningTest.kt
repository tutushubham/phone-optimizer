package guards

import org.gradle.api.GradleException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** No key or keystore is made: the "keystore" is an empty file and the other values are dummies. */
class SideloadSigningTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val repo by lazy { folder.newFolder("repo") }
    private val outside by lazy { folder.newFile("outside.jks") }

    private fun resolve(
        path: String?,
        other: String? = "dummy",
    ) = SideloadSigning.resolve(repo) { property, _ -> if (property.endsWith("storeFile")) path else other }

    @Test
    fun nothingSetMeansNoSigning() {
        assertNull(resolve(null, null))
        assertNull(resolve("", " "))
    }

    @Test
    fun allSetOutsideTheRepoSigns() {
        assertEquals(outside, resolve(outside.path)?.storeFile)
    }

    @Test
    fun partialRelativeMissingOrInRepoFails() {
        val inside = File(repo, "key.jks").apply { writeText("") }
        assertThrows(GradleException::class.java) { resolve(outside.path, null) }
        assertThrows(GradleException::class.java) { resolve(null) }
        assertThrows(GradleException::class.java) { resolve("outside.jks") }
        assertThrows(GradleException::class.java) { resolve(File(folder.root, "absent.jks").path) }
        assertThrows(GradleException::class.java) { resolve(inside.path) }
        assertThrows(GradleException::class.java) { resolve(File(repo, "../repo/key.jks").absolutePath) }
    }

    @Test
    fun variableNamesMatchTheReadme() {
        assertEquals("PHONEOPTIMIZER_SIGNING_STORE_FILE", SideloadSigning.SETTINGS["phoneoptimizer.signing.storeFile"])
        assertEquals("PHONEOPTIMIZER_SIGNING_KEY_PASSWORD", SideloadSigning.SETTINGS["phoneoptimizer.signing.keyPassword"])
    }
}
