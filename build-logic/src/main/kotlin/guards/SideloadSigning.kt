package guards

import org.gradle.api.GradleException
import java.io.File

/**
 * The owner's sideload keystore, held outside the repo. Each value is a Gradle property (user-level
 * `gradle.properties`) or an environment variable. None set: no signing, the release APK is unsigned.
 * Some set, or a keystore that is relative, missing or inside the repo: the build fails. Messages name
 * settings, never values.
 */
class SideloadSigning(
    val storeFile: File,
    val storePassword: String,
    val keyAlias: String,
    val keyPassword: String,
) {
    companion object {
        /** Gradle property to environment variable. */
        val SETTINGS =
            listOf("storeFile", "storePassword", "keyAlias", "keyPassword").associate { name ->
                "phoneoptimizer.signing.$name" to
                    "PHONEOPTIMIZER_SIGNING_" + name.replace(Regex("[A-Z]")) { "_" + it.value }.uppercase()
            }

        fun resolve(
            repo: File,
            value: (property: String, variable: String) -> String?,
        ): SideloadSigning? {
            val values = SETTINGS.map { (property, variable) -> value(property, variable)?.takeIf { it.isNotBlank() } }
            if (values.all { it == null }) return null
            val missing = SETTINGS.keys.filterIndexed { index, _ -> values[index] == null }
            if (missing.isNotEmpty()) fail("incomplete, not set: ${missing.joinToString()}")
            val (path, storePassword, keyAlias, keyPassword) = values.map { it.orEmpty() }
            val file = File(path)
            if (!file.isAbsolute) fail("storeFile must be an absolute path")
            if (file.canonicalFile.startsWith(repo.canonicalFile)) fail("storeFile must be outside the repo")
            if (!file.isFile) fail("storeFile is not a file")
            return SideloadSigning(file, storePassword, keyAlias, keyPassword)
        }

        private fun fail(reason: String): Nothing = throw GradleException("Sideload signing (phoneoptimizer.signing.*): $reason.")
    }
}
