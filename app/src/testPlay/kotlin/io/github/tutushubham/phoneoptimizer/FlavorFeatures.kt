package io.github.tutushubham.phoneoptimizer

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** play has no feature of its own; this stands in for the module that full's tests uninstall. */
@Module
@InstallIn(SingletonComponent::class)
object FlavorFeatureModule

@Module
@InstallIn(SingletonComponent::class)
object LargeFilesFeatureModule

internal val flavorFeatures = emptySet<String>()
