package io.github.tutushubham.phoneoptimizer.di

import io.github.tutushubham.feature.DistributionClass
import io.github.tutushubham.feature.FeatureEntry
import io.github.tutushubham.phoneoptimizer.BuildConfig

/**
 * D5: a flavor's registry holds only the distribution classes `distribution-policy` allows it (`<flavor>.allowedClass`).
 * Every [FeatureEntry] must declare its class: the member is abstract and non-null, so a feature without one does not compile.
 */
object DistributionGate {
    val allowed: Set<DistributionClass> = parse(BuildConfig.ALLOWED_DISTRIBUTION_CLASSES)

    fun parse(classes: String): Set<DistributionClass> =
        classes
            .split(",")
            .map { DistributionClass.valueOf(it.trim()) }
            .toSet()

    fun violations(
        entries: Collection<FeatureEntry>,
        allowed: Set<DistributionClass>,
    ): List<String> = entries.filter { it.distributionClass !in allowed }.map { "${it.id}: ${it.distributionClass}" }
}
