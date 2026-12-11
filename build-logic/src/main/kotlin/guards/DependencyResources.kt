package guards

import org.gradle.api.artifacts.Configuration
import org.gradle.api.attributes.Attribute
import org.gradle.api.file.FileCollection

/** The `android-res` artifacts of a configuration's dependencies, for the D4 guard. */
object DependencyResources {
    val ARTIFACT_TYPE: Attribute<String> = Attribute.of("artifactType", String::class.java)

    /** Not lenient: a dependency that fails to resolve fails the guard instead of being skipped. */
    fun of(configuration: Configuration): FileCollection =
        configuration.incoming.artifactView { attributes { attribute(ARTIFACT_TYPE, "android-res") } }.files
}
