package io.github.tutushubham.phoneoptimizer

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.tutushubham.phoneoptimizer.feature.cachehelper.CacheHelperFeature
import io.github.tutushubham.phoneoptimizer.feature.cachehelper.CacheHelperModule

/** play has no feature of its own; this stands in for the module that full's tests uninstall. */
@Module
@InstallIn(SingletonComponent::class)
object FlavorFeatureModule

@Module
@InstallIn(SingletonComponent::class)
object LargeFilesFeatureModule

internal val flavorFeatures = emptySet<String>()

/** The cache feature of this flavor (F4). */
typealias CacheFeatureModule = CacheHelperModule
typealias CacheFeature = CacheHelperFeature
