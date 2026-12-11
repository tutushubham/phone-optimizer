package guards

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.component.ModuleComponentSelector
import org.gradle.api.artifacts.component.ProjectComponentIdentifier
import org.gradle.api.artifacts.component.ProjectComponentSelector
import org.gradle.api.artifacts.result.ResolvedComponentResult
import org.gradle.api.artifacts.result.ResolvedDependencyResult
import org.gradle.api.artifacts.result.UnresolvedDependencyResult
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/** A flavor's classpaths hold no banned project or library (D2, D3, X8, AD6). */
abstract class ClasspathGuard : DefaultTask() {
    @get:Input
    abstract val flavor: Property<String>

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val policy: RegularFileProperty

    /** Resolved dependencies: ":path" for a project, "group:module" for an external library. */
    @get:Input
    abstract val components: SetProperty<String>

    @TaskAction
    fun check() {
        if (components.get().isEmpty()) throw GradleException("$name (${flavor.get()}): no dependencies found; the classpath was not resolved")
        val banned = DistributionPolicy.parse(policy.get().asFile.readText()).list("${flavor.get()}.bannedClasspath")
        val violations = components.get().sorted().filter { component -> banned.any { DistributionPolicy.matches(it, component) } }
        if (violations.isNotEmpty()) {
            throw GradleException("$name (${flavor.get()}): banned on the classpath\n" + violations.joinToString("\n") { "  $it" })
        }
    }

    companion object {
        /** Every component reachable from [root], declared ones that failed to resolve included. */
        fun collect(root: ResolvedComponentResult): Set<String> {
            val seen = mutableSetOf<ResolvedComponentResult>()
            val queue = ArrayDeque(listOf(root))
            val found = mutableSetOf<String>()
            while (queue.isNotEmpty()) {
                val next = queue.removeFirst()
                if (!seen.add(next)) continue
                if (next != root) {
                    when (val id = next.id) {
                        is ProjectComponentIdentifier -> found += id.projectPath
                        is ModuleComponentIdentifier -> found += "${id.group}:${id.module}"
                    }
                }
                next.dependencies.forEach { dependency ->
                    when (dependency) {
                        is ResolvedDependencyResult -> queue.add(dependency.selected)
                        is UnresolvedDependencyResult ->
                            when (val requested = dependency.requested) {
                                is ProjectComponentSelector -> found += requested.projectPath
                                is ModuleComponentSelector -> found += "${requested.group}:${requested.module}"
                            }
                    }
                }
            }
            return found
        }
    }
}
