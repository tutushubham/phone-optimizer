package io.github.tutushubham.phoneoptimizer

import io.github.tutushubham.phoneoptimizer.advanced.junkscan.JunkScanModule
import io.github.tutushubham.phoneoptimizer.advanced.largefiles.LargeFilesModule

/** The features only this flavor has, for tests that uninstall or name every feature. */
typealias FlavorFeatureModule = JunkScanModule
typealias LargeFilesFeatureModule = LargeFilesModule

internal val flavorFeatures = setOf("junk-scan", "large-files")
