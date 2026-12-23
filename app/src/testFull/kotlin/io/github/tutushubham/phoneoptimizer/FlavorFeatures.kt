package io.github.tutushubham.phoneoptimizer

import io.github.tutushubham.phoneoptimizer.advanced.junkscan.JunkScanModule

/** The features only this flavor has, for tests that uninstall or name every feature. */
typealias FlavorFeatureModule = JunkScanModule

internal val flavorFeatures = setOf("junk-scan")
