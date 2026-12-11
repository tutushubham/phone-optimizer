package guards

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory

/** A flavor's merged manifest holds no banned permission or component (X8 for full; D3, X8, AD6 for play). */
abstract class ManifestGuard : DefaultTask() {
    @get:Input
    abstract val flavor: Property<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val policy: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifest: RegularFileProperty

    @TaskAction
    fun check() {
        val rules = DistributionPolicy.parse(policy.get().asFile.readText())
        val permissions = rules.list("${flavor.get()}.bannedPermission")
        val components = rules.optional("${flavor.get()}.bannedComponent")
        val elements =
            DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(manifest.get().asFile).getElementsByTagName("*")
        if (elements.length == 0) throw GradleException("$name: ${manifest.get().asFile} is empty")
        val violations = sortedSetOf<String>()
        for (index in 0 until elements.length) {
            val element = elements.item(index) as Element
            val name = element.getAttribute("android:name")
            val guardedBy = element.getAttribute("android:permission")
            if (element.tagName.startsWith("uses-permission") && permissions.any { DistributionPolicy.matches(it, name) }) {
                violations += "permission $name"
            }
            if (element.tagName in COMPONENTS) {
                if (components.any { DistributionPolicy.matches(it, name) }) violations += "${element.tagName} $name"
                if (permissions.any { DistributionPolicy.matches(it, guardedBy) }) {
                    violations += "${element.tagName} $name guarded by $guardedBy"
                }
            }
        }
        if (violations.isNotEmpty()) {
            throw GradleException("$name (${flavor.get()}): banned in ${manifest.get().asFile}\n" + violations.joinToString("\n") { "  $it" })
        }
    }

    private companion object {
        val COMPONENTS = setOf("activity", "activity-alias", "service", "receiver", "provider")
    }
}
