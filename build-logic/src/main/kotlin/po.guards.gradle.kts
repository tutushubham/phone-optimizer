// Distribution guards (docs/architecture.md 8). The per-variant guards are wired in app/build.gradle.kts,
// which owns the variant API; this plugin puts the guard classes on the classpath and adds the X9 copy guard.
import guards.CopyGuard

val copyGuard =
    tasks.register<CopyGuard>("copyGuard") {
        policy.set(rootProject.layout.projectDirectory.file("distribution-policy"))
        key.set("copy.banned")
        resources.from(fileTree("src") { include("*/res/values*/*.xml") })
    }
tasks.matching { it.name == "check" }.configureEach { dependsOn(copyGuard) }
