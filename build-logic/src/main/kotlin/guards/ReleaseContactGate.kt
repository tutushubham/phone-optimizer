package guards

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction

/** X5: no release is assembled or bundled while About's contact is not an address. Fails closed on a missing value. */
abstract class ReleaseContactGate : DefaultTask() {
    @get:Input
    abstract val contact: Property<String>

    @TaskAction
    fun check() {
        val value = contact.get().trim()
        if (value.startsWith("NOT SET") || "@" !in value || value.any { it.isWhitespace() }) {
            throw GradleException("$name: the About contact is not an address (X5): \"$value\". Set about_contact_placeholder.")
        }
    }

    companion object {
        /** The text of the string resource [key] in [xml], or "" when there is none. */
        fun stringResource(
            xml: String,
            key: String,
        ): String = Regex("<string name=\"$key\"[^>]*>(.*?)</string>").find(xml)?.groupValues?.get(1).orEmpty()
    }
}
