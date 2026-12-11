package io.github.tutushubham.phoneoptimizer.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import io.github.tutushubham.feature.FeatureEntry
import io.github.tutushubham.feature.FeatureRegistry
import javax.inject.Singleton

/**
 * Feature modules contribute their [FeatureEntry] with `@Binds @IntoSet` (docs/tech-stack.md, DI), so a flavor
 * includes or omits a feature by its dependencies alone. The set may be empty: the shell then shows Home's empty state.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class FeatureModule {
    @Multibinds
    abstract fun featureEntries(): Set<FeatureEntry>

    companion object {
        @Provides
        @Singleton
        fun featureRegistry(entries: Set<@JvmSuppressWildcards FeatureEntry>): FeatureRegistry {
            val violations = DistributionGate.violations(entries, DistributionGate.allowed)
            check(violations.isEmpty()) { "Features not allowed in this build (D5, distribution-policy): $violations" }
            return FeatureRegistry(entries)
        }
    }
}
