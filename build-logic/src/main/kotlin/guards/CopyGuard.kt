package guards

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory

/** No string resource matches a banned pattern: booster copy (X9) or removed features in play (D4). */
abstract class CopyGuard : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val policy: RegularFileProperty

    /** The policy key whose values are the banned patterns (case-insensitive regular expressions). */
    @get:Input
    abstract val key: Property<String>

    /** Values XML files, or resource directories searched for values*&#47;*.xml. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val resources: ConfigurableFileCollection

    /** Dependency resources (see [DependencyResources]), reported apart so they cannot hide behind the app's own. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val dependencyResources: ConfigurableFileCollection

    /** When true, the dependencies must contribute at least one values file, so the check cannot pass on nothing. */
    @get:Input
    abstract val requireDependencyResources: Property<Boolean>

    init {
        requireDependencyResources.convention(false)
    }

    @TaskAction
    fun check() {
        val patterns =
            DistributionPolicy.parse(policy.get().asFile.readText()).list(key.get()).map { Regex(it, RegexOption.IGNORE_CASE) }
        val dependencyFiles = valuesFiles(dependencyResources)
        if (requireDependencyResources.get() && dependencyFiles.isEmpty()) {
            throw GradleException("$name: no dependency string resources to check")
        }
        val files = (valuesFiles(resources) + dependencyFiles).distinct().sorted()
        if (files.isEmpty()) throw GradleException("$name: no string resources to check")
        val builder = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        val violations = mutableListOf<String>()
        files.forEach { file ->
            val children = builder.parse(file).documentElement.childNodes
            for (index in 0 until children.length) {
                val element = children.item(index) as? Element ?: continue
                if (element.tagName !in TEXT_TAGS) continue
                patterns.find { it.containsMatchIn(element.textContent) }?.let {
                    violations += "$file: ${element.getAttribute("name")} matches \"${it.pattern}\""
                }
            }
        }
        if (violations.isNotEmpty()) {
            throw GradleException("$name (${key.get()}):\n" + violations.joinToString("\n") { "  $it" })
        }
    }

    private fun valuesFiles(collection: ConfigurableFileCollection) =
        collection.files.flatMap { file -> if (file.isDirectory) file.walk().filter(::isValues).toList() else listOf(file) }.filter { it.isFile }

    private fun isValues(file: java.io.File) = file.isFile && file.extension == "xml" && file.parentFile.name.startsWith("values")

    private companion object {
        val TEXT_TAGS = setOf("string", "string-array", "plurals")
    }
}
